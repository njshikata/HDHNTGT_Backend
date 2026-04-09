package com.example.demo.chucnnang.esp32.Create_Device;

import lombok.Data;

@Data
public class DeviceRegistrationRequest {
    private String macAddress;
    private String deviceName;
}
