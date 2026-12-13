package com.uai.hackaton_base.modules.items.infrastructure;

import com.uai.hackaton_base.modules.items.domain.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    // Spring Data genera las consultas a partir del nombre del método
    List<Item> findByStatusIgnoreCase(String status);

    List<Item> findByNameContainingIgnoreCase(String name);

    List<Item> findByNameContainingIgnoreCaseAndStatusIgnoreCase(String name, String status);
}
