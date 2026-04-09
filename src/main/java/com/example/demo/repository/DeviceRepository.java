package com.example.demo.repository;

import com.example.demo.enity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    // Rất quan trọng: ESP32 sẽ gửi MAC lên để Server nhận diện đúng thiết bị
    Optional<Device> findByMacAddress(String macAddress);

}