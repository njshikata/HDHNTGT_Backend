package com.example.demo.chucnnang.ESP_2.dto;

import lombok.Data;

@Data
public class HomeSyncRequest {
    private String macAddress;
    private Double temperature;
    private Double humidity;
}