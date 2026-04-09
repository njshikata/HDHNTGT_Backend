package com.example.demo.chucnnang.esp32.thietbi.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class DeviceSnapshot {
    private String macAddress;
    private String deviceName;
    private Boolean isOnline;

    // --- MỚI BỔ SUNG ĐỂ TRẢ VỀ ĐỦ THÔNG TIN ---
    private String doorStatus;      // Cửa mở hay đóng
    private String alarmStatus;     // Còi hú hay không
    private String lcdText;         // Chữ đang hiện trên màn hình LCD

    private LocalDateTime lastSync;

    // Mảng này sẽ tự động chứa TẤT CẢ: Lửa, Gas, PIR, IR, Rung, Hành trình...
    private List<DeviceLogResponse> components;
    private Boolean buzzerEnabled;
}