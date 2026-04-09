package com.example.demo.chucnnang.esp32.SwictHT;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor

public class AssetSecurityRequest {
    private String macAddress;
    private String assetStatus;  // "SECURED" hoặc "STOLEN!!!"
    private Boolean alertActive; // Trạng thái còi báo động hiện tại (ON/OFF)
    private String timestamp;    // Thời gian định dạng chuỗi cho dễ đọc
}