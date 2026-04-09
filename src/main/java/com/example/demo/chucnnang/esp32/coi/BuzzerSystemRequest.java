package com.example.demo.chucnnang.esp32.coi;

import lombok.Data;

// File: BuzzerSystemRequest.java
@Data
public class BuzzerSystemRequest {
    private String macAddress;
    private Boolean enabled; // true: cho phép kêu, false: tắt hẳn
}
