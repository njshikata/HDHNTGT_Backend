package com.example.demo.chucnnang.ESP_2.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class HomeDisplayResponse {
    private String text;         // Nội dung hiện OLED
    private String lightStatus;  // "ON" hoặc "OFF" để ESP32 bật Pin 32
}
