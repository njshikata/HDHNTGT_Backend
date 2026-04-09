package com.example.demo.chucnnang.DataBanDau;

import lombok.Data;

@Data
public class DeviceSyncAllRequest {
    private String macAddress;
    private Integer fire;          // Số đo lửa thực tế
    private Integer gas;           // Số đo gas thực tế
    private String motion;         // "YES" hoặc "NO" (PIR)
    private String ir_blocked;     // "YES" hoặc "NO" (IR)
    private String vibration;      // "YES" hoặc "NO" (Rung)
    private String asset;          // "SECURED" hoặc "STOLEN!!!"
    private String door;           // "OPEN" hoặc "CLOSED"
    private Boolean isLocalAlarm;  // Cờ báo động tại chỗ (Buzzer/Led vàng)
}