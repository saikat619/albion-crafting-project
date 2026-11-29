package com.albion.itemstore.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Builder
@Table(name = "items", indexes = {
        @Index(name = "idx_items_unique_name", columnList = "uniqueName", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Albion's internal item code, e.g. T4_BAG, T5_SWORD@2
     */
    @Column(nullable = false, unique = true, length = 150)
    private String uniqueName;

    @Column(length = 255)
    private String displayName;

    private Integer tier;

    private Integer enchantment;

    @Column(length = 100)
    private String category;

    @Column(length = 100)
    private String subCategory;

    @Column(length = 500)
    private String iconUrl;

    private LocalDateTime lastUpdated;
}
