package com.albion.itemstore.service;

import com.albion.itemstore.dto.AlbionPriceResponse;
import com.albion.itemstore.model.Item;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Talks to the two upstream data sources:
 *  - the ao-bin-dumps item catalog (names / tiers / categories)
 *  - the Albion Online Data Project (AODP, aka "Albion 2D") market price API
 */
@Slf4j
@Service
public class AlbionApiService {

    private static final Pattern TIER_PATTERN = Pattern.compile("^T(\\d)_");
    private static final Pattern ENCHANT_PATTERN = Pattern.compile("@(\\d)$");

    private final RestTemplate restTemplate;

    @Value("${albion.api.item-catalog-url}")
    private String itemCatalogUrl;

    @Value("${albion.api.prices-base-url}")
    private String pricesBaseUrl;

    public AlbionApiService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Downloads the full item catalog (community-maintained ao-bin-dumps export)
     * and maps it into our Item entity. This is the item metadata source since
     * the AODP price API only deals in item codes, not names/categories.
     */
    public List<Item> fetchItemCatalog() {
        log.info("Fetching item catalog from {}", itemCatalogUrl);
        JsonNode root = restTemplate.getForObject(itemCatalogUrl, JsonNode.class);
        List<Item> items = new ArrayList<>();

        if (root == null || !root.isArray()) {
            log.warn("Item catalog response was empty or not an array");
            return items;
        }

        for (JsonNode node : root) {
            String uniqueName = textOrNull(node, "UniqueName");
            if (uniqueName == null) {
                continue;
            }

            Item item = new Item();
            item.setUniqueName(uniqueName);
            item.setDisplayName(extractDisplayName(node, uniqueName));
            item.setTier(extractTier(uniqueName));
            item.setEnchantment(extractEnchantment(uniqueName));
            item.setCategory(textOrNull(node, "Category"));
            item.setSubCategory(textOrNull(node, "Subcategory"));
            item.setIconUrl("https://render.albiononline.com/v1/item/" + uniqueName + ".png");
            item.setLastUpdated(LocalDateTime.now());

            items.add(item);
        }

        log.info("Parsed {} items from catalog", items.size());
        return items;
    }

    /**
     * Calls the AODP prices endpoint for a batch of item codes.
     * Keep batches modest (~100-150 items) since the item list goes in the URL path.
     */
    public List<AlbionPriceResponse> fetchPrices(List<String> itemUniqueNames, List<String> cities, List<Integer> qualities) {
        if (itemUniqueNames.isEmpty()) {
            return new ArrayList<>();
        }

        String itemsParam = String.join(",", itemUniqueNames);
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(pricesBaseUrl + "/" + itemsParam);

        if (cities != null && !cities.isEmpty()) {
            builder.queryParam("locations", String.join(",", cities));
        }
        if (qualities != null && !qualities.isEmpty()) {
            StringBuilder q = new StringBuilder();
            for (int i = 0; i < qualities.size(); i++) {
                if (i > 0) q.append(",");
                q.append(qualities.get(i));
            }
            builder.queryParam("qualities", q.toString());
        }

        String url = builder.build().toUriString();
        log.debug("Fetching prices: {}", url);

        AlbionPriceResponse[] response = restTemplate.getForObject(url, AlbionPriceResponse[].class);
        if (response == null) {
            return new ArrayList<>();
        }
        List<AlbionPriceResponse> result = new ArrayList<>();
        for (AlbionPriceResponse r : response) {
            result.add(r);
        }
        return result;
    }

    private String extractDisplayName(JsonNode node, String fallback) {
        JsonNode localized = node.get("LocalizedNames");
        if (localized != null && localized.has("EN-US")) {
            return localized.get("EN-US").asText();
        }
        String name = textOrNull(node, "Name");
        return name != null ? name : fallback;
    }

    private Integer extractTier(String uniqueName) {
        Matcher m = TIER_PATTERN.matcher(uniqueName);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return null;
    }

    private Integer extractEnchantment(String uniqueName) {
        Matcher m = ENCHANT_PATTERN.matcher(uniqueName);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 0;
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull()) ? null : child.asText();
    }
}
