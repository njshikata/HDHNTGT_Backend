package com.example.demo.repository;

import com.example.demo.enity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    // Tìm linh kiện trong kho theo tên
    Inventory findByComponentName(String name);
}