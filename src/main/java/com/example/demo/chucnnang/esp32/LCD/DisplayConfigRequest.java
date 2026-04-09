package com.example.demo.chucnnang.esp32.LCD;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor // Thêm cái này để nhận 2 tham số
@NoArgsConstructor
public class DisplayConfigRequest {
    private String macAddress;
    private Boolean isCustomMode; // Khớp với trường isCustomTextMode trong Entity
    private String text;
}
