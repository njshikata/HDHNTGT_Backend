package com.example.demo.chucnnang.esp32.coi;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AlarmCommandRequest {
    private String macAddress; // Địa chỉ MAC của ESP32
    private String command;    // Truyền vào "ON" để bật còi, "OFF" để tắt còi
}
