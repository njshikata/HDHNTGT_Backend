package com.example.demo.chucnnang.ESP_2.dto;

import lombok.Data;

@Data
public class OledTextRequest {
    private String macAddress;
    private String text; // Nội dung tối đa 32 ký tự (2 dòng OLED)
}
