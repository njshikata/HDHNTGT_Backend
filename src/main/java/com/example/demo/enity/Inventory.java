package com.example.demo.enity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "inventory")
@Data // Tự tạo Getter, Setter, toString, equals, hashCode
@Builder // Hỗ trợ khởi tạo đối tượng nhanh: Inventory.builder().name("...").build()
@NoArgsConstructor
@AllArgsConstructor
public class Inventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String componentName; // Ví dụ: "ESP32 DevKit", "Servo MG90S"

    private Integer totalQuantity; // Tổng số lượng trong kho
    private Integer usedQuantity;  // Số lượng đã sử dụng trong các Task
    private String unit;           // "Cái", "Bộ"
}