package com.albion.itemstore.service;

import com.albion.itemstore.dto.AlbionPriceResponse;
import com.albion.itemstore.model.Item;
import com.albion.itemstore.service.config.ApiProperties;
import com.albion.itemstore.util.DataExtractor;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Talks to the two upstream data sources:
 * - the ao-bin-dumps item catalog (names / tiers / categories)
 * - the Albion Online Data Project (AODP, aka "Albion 2D") market price API
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlbionApiService {

    private static final String LOCATION_QUERY_PARAM = "locations";
    private static final String UNIQUE_NAME_FIELD = "UniqueName";

    private final RestTemplate restTemplate;
    private final ApiProperties properties;
    private final ItemCatalogMapper mapper;

    /**
     * Downloads the full item catalog (community-maintained ao-bin-dumps export)
     * and maps it into our Item entity. This is the item metadata source since
     * the AODP price API only deals in item codes, not names/categories.
     */
    public List<Item> fetchItemCatalog() {
        log.info("Fetching item catalog from {}", properties.getItemCatalogUrl());
        JsonNode root = restTemplate.getForObject(properties.getItemCatalogUrl(), JsonNode.class);

        if (root == null || !root.isArray()) {
            log.warn("Item catalog response was empty or not an array");
            return Collections.emptyList();
        }

        List<Item> items = mapCatalogItems(root);
        log.info("Parsed {} items from catalog", items.size());
        return items;
    }

    /**
     * Calls the AODP prices endpoint for a batch of item codes.
     * Keep batches modest (~100-150 items) since the item list goes in the URL path.
     */
    public List<AlbionPriceResponse> fetchPrices(List<String> itemNames, List<String> cities, List<Integer> qualities) {
        if (itemNames.isEmpty()) {
            log.debug("Fetching price: item names were empty");
            return Collections.emptyList();
        }

        String url = buildUrl(itemNames, cities, qualities);
        log.debug("Fetching prices: {}", url);

        AlbionPriceResponse[] response = restTemplate.getForObject(url, AlbionPriceResponse[].class);

        if (response == null) {
            log.debug("Fetching price: response from API was null");
            return Collections.emptyList();
        }

        return new ArrayList<>(Arrays.asList(response));
    }

    private List<Item> mapCatalogItems(JsonNode data) {
        List<Item> items = new ArrayList<>();

        for (JsonNode node : data) {
            String uniqueName = DataExtractor.extractTextOrNull(node, UNIQUE_NAME_FIELD);
            if (uniqueName == null) {
                continue;
            }
            items.add(mapper.toItem(uniqueName, node));
        }

        return items;
    }

    private String buildUrl(List<String> itemNames, List<String> cities, List<Integer> qualities) {
        String params = String.join(",", itemNames);
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(properties.getPricesBaseUrl() + "/" + params);

        addCityFilter(cities, builder);
        processQualities(qualities, builder);

        return builder.build().toUriString();
    }

    private void addCityFilter(List<String> cities, UriComponentsBuilder builder) {
        if (CollectionUtils.isEmpty(cities)) {
            log.debug("List of cities was empty");
            return;
        }
        builder.queryParam(LOCATION_QUERY_PARAM, String.join(",", cities));
    }

    private void processQualities(List<Integer> qualities, UriComponentsBuilder builder) {
        if (CollectionUtils.isEmpty(qualities)) {
            log.debug("List of qualities was empty");
            return;
        }
        StringBuilder quality = new StringBuilder();
        for (int i = 0; i < qualities.size(); i++) {
            if (i > 0) {
                quality.append(",");
            }
            quality.append(qualities.get(i));
        }
        builder.queryParam("qualities", quality.toString());
    }

}
