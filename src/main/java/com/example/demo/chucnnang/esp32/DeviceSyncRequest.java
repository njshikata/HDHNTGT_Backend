package com.example.demo.chucnnang.esp32;

import lombok.Data;

@Data
public class DeviceSyncRequest {
    private String macAddress;    // Để định danh con ESP32 nào gửi
    private String componentName; // Để biết linh kiện nào (DHT11, RFID...)
    private String value;         // Giá trị: "28.5C", "DETECTED"...
    private String statusMsg;     // Tin nhắn: "MO_CUA_RFID", "CO_TRM"...
    private Boolean isAlarm;      // Có phải sự kiện khẩn cấp (ISR) không?
}
