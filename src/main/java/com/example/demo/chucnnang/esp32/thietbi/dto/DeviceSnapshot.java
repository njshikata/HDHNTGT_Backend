package com.example.demo.chucnnang.esp32.thietbi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceSnapshot {
    private String macAddress;
    private String deviceName;
    private Boolean isOnline;

    // --- CÁC TRẠNG THÁI CHẤP HÀNH (ACTUATORS) ---
    private String doorStatus;      // "OPEN" hoặc "CLOSED"
    private String alarmStatus;     // "ON" hoặc "OFF" (Còi/Đèn báo động 17)
    private String lcdText;         // Nội dung đang hiển thị trên LCD/OLED

    // --- CẤU HÌNH HỆ THỐNG (SETTINGS) ---
    private Boolean buzzerEnabled;         // Trạng thái còi chíp hệ thống (Buzzer System)
    private Boolean isIntruderMailEnabled; // Cờ bật/tắt gửi mail khi có người
    private Boolean isAssetMailEnabled;    // Cờ bật/tắt gửi mail khi mất đồ

    private LocalDateTime lastSync;

    // --- DANH SÁCH CẢM BIẾN (SENSORS) ---
    // Chứa: NHIET_DO, DO_AM, CAM_BIEN_LUA, CAM_BIEN_GAS, CHUYEN_DONG_PIR, RUNG_LAC...
    private List<DeviceLogResponse> components;

    /**
     * Hàm tiện ích giúp lấy nhanh giá trị của 1 linh kiện trong list components
     */
    public String getComponentValue(String name) {
        if (components == null) return "N/A";
        return components.stream()
                .filter(c -> c.getComponentName().equalsIgnoreCase(name))
                .map(DeviceLogResponse::getLatestValue)
                .findFirst()
                .orElse("N/A");
    }
}