package com.albion.itemstore.service;

import com.albion.itemstore.dto.AlbionPriceResponse;
import com.albion.itemstore.model.Item;
import com.albion.itemstore.model.ItemPrice;
import com.albion.itemstore.repository.ItemPriceRepository;
import com.albion.itemstore.repository.ItemRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class ItemSyncService {

    private final AlbionApiService albionApiService;
    private final ItemRepository itemRepository;
    private final ItemPriceRepository itemPriceRepository;

    @Value("${albion.sync.cities}")
    private String citiesConfig;

    @Value("${albion.sync.qualities}")
    private String qualitiesConfig;

    @Value("${albion.sync.batch-size:150}")
    private int batchSize;

    public ItemSyncService(AlbionApiService albionApiService,
                            ItemRepository itemRepository,
                            ItemPriceRepository itemPriceRepository) {
        this.albionApiService = albionApiService;
        this.itemRepository = itemRepository;
        this.itemPriceRepository = itemPriceRepository;
    }

    /**
     * Pulls the full item catalog and upserts it into MySQL.
     * Scheduled to run rarely since the catalog barely changes between game patches.
     */
    @Scheduled(cron = "${albion.sync.items-cron:0 0 3 * * *}")
    public int syncItemCatalog() {
        List<Item> fetched = albionApiService.fetchItemCatalog();
        int upserted = 0;

        for (Item incoming : fetched) {
            itemRepository.findByUniqueName(incoming.getUniqueName())
                    .ifPresentOrElse(existing -> {
                        existing.setDisplayName(incoming.getDisplayName());
                        existing.setTier(incoming.getTier());
                        existing.setEnchantment(incoming.getEnchantment());
                        existing.setCategory(incoming.getCategory());
                        existing.setSubCategory(incoming.getSubCategory());
                        existing.setIconUrl(incoming.getIconUrl());
                        existing.setLastUpdated(LocalDateTime.now());
                        itemRepository.save(existing);
                    }, () -> itemRepository.save(incoming));
            upserted++;
        }

        log.info("Item catalog sync complete: {} items upserted", upserted);
        return upserted;
    }

    /**
     * Pulls current market prices for every item we know about, batching
     * requests so the URL doesn't get too long, and stores a snapshot row
     * per (item, city, quality) combination.
     */
    @Scheduled(cron = "${albion.sync.prices-cron:0 */30 * * * *}")
    public int syncAllPrices() {
        List<String> allItemNames = itemRepository.findAll().stream()
                .map(Item::getUniqueName)
                .toList();

        return syncPricesFor(allItemNames);
    }

    public int syncPricesFor(List<String> itemUniqueNames) {
        if (CollectionUtils.isEmpty(itemUniqueNames)) {
            log.warn("No items to sync prices for. Run /api/sync/items first.");
            return 0;
        }

        List<String> cities = Arrays.asList(citiesConfig.split(","));
        List<Integer> qualities = Arrays.stream(qualitiesConfig.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .toList();

        int totalSaved = 0;
        for (int i = 0; i < itemUniqueNames.size(); i += batchSize) {
            List<String> batch = itemUniqueNames.subList(i, Math.min(i + batchSize, itemUniqueNames.size()));
            try {
                List<AlbionPriceResponse> prices = albionApiService.fetchPrices(batch, cities, qualities);
                totalSaved += saveSnapshots(prices);
            } catch (Exception e) {
                log.error("Failed to fetch/save price batch starting at index {}: {}", i, e.getMessage());
            }
        }

        log.info("Price sync complete: {} price snapshots saved", totalSaved);
        return totalSaved;
    }

    private int saveSnapshots(List<AlbionPriceResponse> prices) {
        List<ItemPrice> toSave = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (AlbionPriceResponse p : prices) {
            // The AODP API returns rows even when a city/item pair has no listings
            // (all zeros) — skip those so we don't fill the table with noise.
            if (isEmptySnapshot(p)) {
                continue;
            }

            ItemPrice price = new ItemPrice();
            price.setItemUniqueName(p.getItemId());
            price.setCity(p.getCity());
            price.setQuality(p.getQuality());
            price.setSellPriceMin(p.getSellPriceMin());
            price.setSellPriceMinDate(parseDate(p.getSellPriceMinDate()));
            price.setSellPriceMax(p.getSellPriceMax());
            price.setSellPriceMaxDate(parseDate(p.getSellPriceMaxDate()));
            price.setBuyPriceMin(p.getBuyPriceMin());
            price.setBuyPriceMinDate(parseDate(p.getBuyPriceMinDate()));
            price.setBuyPriceMax(p.getBuyPriceMax());
            price.setBuyPriceMaxDate(parseDate(p.getBuyPriceMaxDate()));
            price.setFetchedAt(now);

            toSave.add(price);
        }

        itemPriceRepository.saveAll(toSave);
        return toSave.size();
    }

    private boolean isEmptySnapshot(AlbionPriceResponse p) {
        return (p.getSellPriceMin() == null || p.getSellPriceMin() == 0)
                && (p.getSellPriceMax() == null || p.getSellPriceMax() == 0)
                && (p.getBuyPriceMin() == null || p.getBuyPriceMin() == 0)
                && (p.getBuyPriceMax() == null || p.getBuyPriceMax() == 0);
    }

    private LocalDateTime parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
