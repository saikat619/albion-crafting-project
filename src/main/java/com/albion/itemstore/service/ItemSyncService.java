package com.albion.itemstore.service;

import com.albion.itemstore.dto.AlbionPriceResponse;
import com.albion.itemstore.model.Item;
import com.albion.itemstore.model.ItemPrice;
import com.albion.itemstore.repository.ItemPriceRepository;
import com.albion.itemstore.repository.ItemRepository;
import com.albion.itemstore.service.config.ApiProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemSyncService {

    private final AlbionApiService albionApiService;
    private final ItemRepository itemRepository;
    private final ItemPriceRepository itemPriceRepository;
    private final ApiProperties properties;
    private final ItemCatalogMapper itemCatalogMapper;
    private final ItemPriceMapper itemPriceMapper;

    /**
     * Pulls the full item catalog and upserts it into MySQL.
     * Scheduled to run rarely since the catalog barely changes between game patches.
     */
    @Scheduled(cron = "#{@apiProperties.itemsCron}")
    public int syncItemCatalog() {
        List<Item> fetched = albionApiService.fetchItemCatalog();
        int upserted = 0;

        for (Item incoming : fetched) {
            upsertItem(incoming);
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
    @Scheduled(cron = "#{@apiProperties.pricesCron}")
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

        List<String> cities = parseConfiguredCities();
        List<Integer> qualities = parseConfiguredQualities();
        int totalSaved = syncPriceBatches(itemUniqueNames, cities, qualities);

        log.info("Price sync complete: {} price snapshots saved", totalSaved);
        return totalSaved;
    }

    private void upsertItem(Item incoming) {
        itemRepository.findByUniqueName(incoming.getUniqueName())
                .ifPresentOrElse(existing -> updateExistingItem(existing, incoming),
                        () -> itemRepository.save(incoming));
    }

    private void updateExistingItem(Item existing, Item incoming) {
        itemCatalogMapper.updateItem(existing, incoming);
        itemRepository.save(existing);
    }

    private List<String> parseConfiguredCities() {
        return Arrays.asList(properties.getCitiesConfig().split(","));
    }

    private List<Integer> parseConfiguredQualities() {
        return Arrays.stream(properties.getQualitiesConfig().split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .toList();
    }

    private int syncPriceBatches(List<String> itemUniqueNames, List<String> cities, List<Integer> qualities) {
        int totalSaved = 0;
        int batchSize = properties.getBatchSize();

        for (int i = 0; i < itemUniqueNames.size(); i += batchSize) {
            List<String> batch = itemUniqueNames.subList(i, Math.min(i + batchSize, itemUniqueNames.size()));
            totalSaved += syncPriceBatch(batch, cities, qualities, i);
        }

        return totalSaved;
    }

    private int syncPriceBatch(List<String> batch, List<String> cities, List<Integer> qualities, int offset) {
        try {
            List<AlbionPriceResponse> prices = albionApiService.fetchPrices(batch, cities, qualities);
            return saveSnapshots(prices);
        } catch (Exception e) {
            log.error("Failed to fetch/save price batch starting at index {}: {}", offset, e.getMessage());
            return 0;
        }
    }

    private int saveSnapshots(List<AlbionPriceResponse> prices) {
        List<ItemPrice> toSave = mapPriceSnapshots(prices);
        itemPriceRepository.saveAll(toSave);
        return toSave.size();
    }

    private List<ItemPrice> mapPriceSnapshots(List<AlbionPriceResponse> prices) {
        List<ItemPrice> snapshots = new ArrayList<>();
        LocalDateTime fetchedAt = LocalDateTime.now();

        for (AlbionPriceResponse price : prices) {
            // Rows with no market listings contain only null or zero prices.
            if (isEmptySnapshot(price)) {
                continue;
            }
            snapshots.add(itemPriceMapper.toItemPrice(price, fetchedAt));
        }

        return snapshots;
    }

    private boolean isEmptySnapshot(AlbionPriceResponse price) {
        return (price.getSellPriceMin() == null || price.getSellPriceMin() == 0)
                && (price.getSellPriceMax() == null || price.getSellPriceMax() == 0)
                && (price.getBuyPriceMin() == null || price.getBuyPriceMin() == 0)
                && (price.getBuyPriceMax() == null || price.getBuyPriceMax() == 0);
    }
}
