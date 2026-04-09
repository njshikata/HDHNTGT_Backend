package com.example.demo.repository;

import com.example.demo.enity.Component;
import com.example.demo.enity.DeviceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DeviceLogRepository extends JpaRepository<DeviceLog, Long> {
    // Lấy danh sách các vụ đột nhập khẩn cấp (isAlarm = true)
    List<DeviceLog> findByIsAlarmTrueOrderByCreatedAtDesc();
    Optional<DeviceLog> findFirstByComponentOrderByCreatedAtDesc(Component component);
    Optional<DeviceLog> findFirstByOrderByCreatedAtDesc();
}