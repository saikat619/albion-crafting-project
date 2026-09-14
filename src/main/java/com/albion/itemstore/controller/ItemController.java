package com.albion.itemstore.controller;

import com.albion.itemstore.model.Item;
import com.albion.itemstore.model.ItemPrice;
import com.albion.itemstore.repository.ItemPriceRepository;
import com.albion.itemstore.repository.ItemRepository;
import com.albion.itemstore.service.ItemSyncService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ItemController {

    private final ItemRepository itemRepository;
    private final ItemPriceRepository itemPriceRepository;
    private final ItemSyncService itemSyncService;

    public ItemController(ItemRepository itemRepository,
                           ItemPriceRepository itemPriceRepository,
                           ItemSyncService itemSyncService) {
        this.itemRepository = itemRepository;
        this.itemPriceRepository = itemPriceRepository;
        this.itemSyncService = itemSyncService;
    }

    @GetMapping("/items")
    public Page<Item> getItems(Pageable pageable) {
        return itemRepository.findAll(pageable);
    }

    @GetMapping("/items/{uniqueName}")
    public ResponseEntity<Item> getItem(@PathVariable String uniqueName) {
        return itemRepository.findByUniqueName(uniqueName)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/items/{uniqueName}/prices")
    public List<ItemPrice> getItemPrices(@PathVariable String uniqueName) {
        return itemPriceRepository.findByItemUniqueNameOrderByFetchedAtDesc(uniqueName);
    }

    @PostMapping("/sync/items")
    public ResponseEntity<Map<String, Object>> syncItems() {
        int count = itemSyncService.syncItemCatalog();
        return ResponseEntity.ok(Map.of("itemsUpserted", count));
    }

    @PostMapping("/sync/prices")
    public ResponseEntity<Map<String, Object>> syncPrices(
            @RequestParam(required = false) List<String> itemUniqueNames) {

        int count = (itemUniqueNames == null || itemUniqueNames.isEmpty())
                ? itemSyncService.syncAllPrices()
                : itemSyncService.syncPricesFor(itemUniqueNames);

        return ResponseEntity.ok(Map.of("priceSnapshotsSaved", count));
    }
}
