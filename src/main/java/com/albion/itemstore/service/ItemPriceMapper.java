package com.albion.itemstore.service;

import com.albion.itemstore.dto.AlbionPriceResponse;
import com.albion.itemstore.model.ItemPrice;
import com.albion.itemstore.util.DataExtractor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ItemPriceMapper {

    public ItemPrice toItemPrice(AlbionPriceResponse response, LocalDateTime fetchedAt) {
        return ItemPrice.builder()
                .itemUniqueName(response.getItemId())
                .city(response.getCity())
                .quality(response.getQuality())
                .sellPriceMin(response.getSellPriceMin())
                .sellPriceMinDate(DataExtractor.parseDate(response.getSellPriceMinDate()))
                .sellPriceMax(response.getSellPriceMax())
                .sellPriceMaxDate(DataExtractor.parseDate(response.getSellPriceMaxDate()))
                .buyPriceMin(response.getBuyPriceMin())
                .buyPriceMinDate(DataExtractor.parseDate(response.getBuyPriceMinDate()))
                .buyPriceMax(response.getBuyPriceMax())
                .buyPriceMaxDate(DataExtractor.parseDate(response.getBuyPriceMaxDate()))
                .fetchedAt(fetchedAt)
                .build();
    }
}
