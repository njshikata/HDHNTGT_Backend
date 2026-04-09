package com.example.demo.repository;

import com.example.demo.enity.Component;
import com.example.demo.enity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ComponentRepository extends JpaRepository<Component, Long> {
    // Tìm tất cả linh kiện của một con ESP32 cụ thể
    List<Component> findByDeviceId(Long deviceId);
    Optional<Component> findByNameAndDevice(String name, Device device);
}