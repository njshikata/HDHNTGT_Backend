package com.example.demo.chucnnang.esp32.door;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor // Thêm cái này để nhận 3 tham số
@NoArgsConstructor  // Thêm cái này cho chắc chắn
public class DoorCommandRequest {
    private String macAddress;
    private String command;
    private String password; // Thêm trường này
}