package com.albion.itemstore.repository;

import com.albion.itemstore.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByUniqueName(String uniqueName);

    boolean existsByUniqueName(String uniqueName);

    List<Item> findByCategory(String category);

    List<Item> findByTier(Integer tier);
}
