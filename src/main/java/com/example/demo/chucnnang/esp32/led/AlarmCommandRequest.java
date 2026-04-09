package com.example.demo.chucnnang.esp32.led;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor // Thêm cái này để nhận 2 tham số
@NoArgsConstructor
public class AlarmCommandRequest {
    private String macAddress;
    private String command; // Chỉ nhận chuỗi: "ON" hoặc "OFF"
}
