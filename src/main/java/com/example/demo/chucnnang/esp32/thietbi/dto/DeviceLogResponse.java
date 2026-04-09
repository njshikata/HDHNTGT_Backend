package com.example.demo.chucnnang.esp32.thietbi.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DeviceLogResponse {
    private String componentName; // Tên linh kiện (DHT11, RFID...)
    private String latestValue;   // Giá trị mới nhất (28.5C, DETECTED)
    private LocalDateTime lastUpdated; // Thời gian cập nhật cuối cùng
    private Boolean isAlarm;      // Có đang báo động không?
}
