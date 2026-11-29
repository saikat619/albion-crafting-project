package com.albion.itemstore.service;

import com.albion.itemstore.model.Item;
import com.albion.itemstore.util.DataExtractor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ItemCatalogMapper {

    private static final String CATEGORY_FIELD_NAME = "Category";
    private static final String SUBCATEGORY_FIELD_NAME = "Subcategory";
    private static final String ICON_URL_TEMPLATE = "https://render.albiononline.com/v1/item/%s.png";

    public Item toItem(String uniqueName, JsonNode node) {
        return Item.builder()
                .uniqueName(uniqueName)
                .displayName(DataExtractor.extractDisplayName(node, uniqueName))
                .tier(DataExtractor.extractTier(uniqueName))
                .enchantment(DataExtractor.extractEnchantment(uniqueName))
                .category(DataExtractor.extractTextOrNull(node, CATEGORY_FIELD_NAME))
                .subCategory(DataExtractor.extractTextOrNull(node, SUBCATEGORY_FIELD_NAME))
                .iconUrl(ICON_URL_TEMPLATE.formatted(uniqueName))
                .lastUpdated(LocalDateTime.now())
                .build();
    }

    public void updateItem(Item existing, Item incoming) {
        existing.setDisplayName(incoming.getDisplayName());
        existing.setTier(incoming.getTier());
        existing.setEnchantment(incoming.getEnchantment());
        existing.setCategory(incoming.getCategory());
        existing.setSubCategory(incoming.getSubCategory());
        existing.setIconUrl(incoming.getIconUrl());
        existing.setLastUpdated(LocalDateTime.now());
    }
}
