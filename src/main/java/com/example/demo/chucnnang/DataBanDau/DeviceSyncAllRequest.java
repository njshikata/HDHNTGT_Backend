package com.example.demo.chucnnang.DataBanDau;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class DeviceSyncAllRequest {
    private String macAddress;
    private Integer fire;          // Số đo lửa thực tế
    private Integer gas;           // Số đo gas thực tế
    private String motion;         // "YES" hoặc "NO" (PIR)

    // 🔥 SỬA CHỖ NÀY: Dùng JsonProperty để ép kiểu JSON, còn tên biến Java viết chuẩn CamelCase
    @JsonProperty("ir_blocked")
    private String irBlocked;      // "YES" hoặc "NO" (IR)

    private String vibration;      // "YES" hoặc "NO" (Rung)
    private String asset;          // "SECURED" hoặc "STOLEN!!!"
    private String door;           // "OPEN" hoặc "CLOSED"
    private Boolean isLocalAlarm;  // Cờ báo động tại chỗ (Buzzer/Led vàng)

    // --- BỔ SUNG CHO ESP2 ---
    private Float temp;            // Nhiệt độ từ DHT11
    private Float humi;            // Độ ẩm từ DHT11

    // 🔥 THÊM CHỖ NÀY: Biến light để hứng dữ liệu bóng đèn
    private String light;          // "ON" hoặc "OFF"
}