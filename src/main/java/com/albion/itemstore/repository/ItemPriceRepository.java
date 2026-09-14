package com.albion.itemstore.repository;

import com.albion.itemstore.model.ItemPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemPriceRepository extends JpaRepository<ItemPrice, Long> {

    List<ItemPrice> findByItemUniqueNameOrderByFetchedAtDesc(String itemUniqueName);

    List<ItemPrice> findByItemUniqueNameAndCity(String itemUniqueName, String city);
}
