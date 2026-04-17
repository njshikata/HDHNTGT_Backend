package com.example.demo.chucnnang.esp32.BaoDong;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmergencyRequest {
    private String macAddress;
    private boolean isEmergency; // true là BẬT, false là TẮT
}