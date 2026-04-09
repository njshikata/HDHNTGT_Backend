package com.example.demo.chucnnang.esp32.password;

import lombok.Data;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor // Thêm cái này để nhận 2 tham số
@NoArgsConstructor
public class ChangePinRequest {
    private String macAddress; // Biết đổi pass của cửa nào
    private String oldPin;     // Xác nhận pass cũ
    private String newPin;     // Pass mới (6 số)
}
