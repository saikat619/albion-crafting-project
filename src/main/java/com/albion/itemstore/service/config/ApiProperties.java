package com.albion.itemstore.service.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Getter
public class ApiProperties {
    @Value("${albion.api.item-catalog-url}")
    private String itemCatalogUrl;

    @Value("${albion.api.prices-base-url}")
    private String pricesBaseUrl;

    @Value("${albion.sync.cities}")
    private String citiesConfig;

    @Value("${albion.sync.qualities}")
    private String qualitiesConfig;

    @Value("${albion.sync.batch-size:150}")
    private int batchSize;

    @Value("${albion.sync.items-cron:0 0 3 * * *}")
    private String itemsCron;

    @Value("${albion.sync.prices-cron:0 */30 * * * *}")
    private String pricesCron;
}
