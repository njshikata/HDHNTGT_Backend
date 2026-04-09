package com.example.demo.chucnnang.esp32.thietbi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeviceExtraResponse {

    private String macAddress;

    // 🔹 LED / Alarm
    private String alarmStatus; // ON / OFF

    // 🔹 LCD
    private String lcdLine1;
    private String lcdLine2;
}
