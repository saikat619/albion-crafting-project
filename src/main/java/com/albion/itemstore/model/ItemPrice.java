package com.albion.itemstore.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Builder
@Table(name = "item_prices", indexes = {
        @Index(name = "idx_prices_item_city_quality", columnList = "itemUniqueName, city, quality")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String itemUniqueName;

    @Column(length = 50)
    private String city;

    private Integer quality;

    private Long sellPriceMin;
    private LocalDateTime sellPriceMinDate;

    private Long sellPriceMax;
    private LocalDateTime sellPriceMaxDate;

    private Long buyPriceMin;
    private LocalDateTime buyPriceMinDate;

    private Long buyPriceMax;
    private LocalDateTime buyPriceMaxDate;

    /**
     * When our own service pulled this snapshot from the API.
     */
    private LocalDateTime fetchedAt;
}
