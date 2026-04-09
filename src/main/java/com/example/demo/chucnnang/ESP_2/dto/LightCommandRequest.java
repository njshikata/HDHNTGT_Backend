package com.example.demo.chucnnang.ESP_2.dto;

import lombok.Data;

@Data
public class LightCommandRequest {
    private String macAddress;
    private String command; // "ON" hoặc "OFF"
}
