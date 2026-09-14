package com.albion.itemstore.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Maps one entry of the array returned by the Albion Online Data Project
 * "prices" endpoint, e.g.:
 * https://www.albion-online-data.com/api/v2/stats/prices/T4_BAG?locations=Caerleon&qualities=1
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AlbionPriceResponse {

    @JsonProperty("item_id")
    private String itemId;

    @JsonProperty("city")
    private String city;

    @JsonProperty("quality")
    private Integer quality;

    @JsonProperty("sell_price_min")
    private Long sellPriceMin;

    @JsonProperty("sell_price_min_date")
    private String sellPriceMinDate;

    @JsonProperty("sell_price_max")
    private Long sellPriceMax;

    @JsonProperty("sell_price_max_date")
    private String sellPriceMaxDate;

    @JsonProperty("buy_price_min")
    private Long buyPriceMin;

    @JsonProperty("buy_price_min_date")
    private String buyPriceMinDate;

    @JsonProperty("buy_price_max")
    private Long buyPriceMax;

    @JsonProperty("buy_price_max_date")
    private String buyPriceMaxDate;
}
