package com.example.demo.chucnnang.ESP_2;

import com.example.demo.chucnnang.ESP_2.dto.HomeDisplayResponse;
import com.example.demo.chucnnang.ESP_2.dto.HomeSyncRequest;
import com.example.demo.chucnnang.ESP_2.dto.LightCommandRequest;
import com.example.demo.chucnnang.ESP_2.dto.OledTextRequest;
import com.example.demo.enity.Component;
import com.example.demo.enity.Device;
import com.example.demo.enity.DeviceLog;
import com.example.demo.repository.ComponentRepository;
import com.example.demo.repository.DeviceLogRepository;
import com.example.demo.repository.DeviceRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class HomeService {
    @Autowired
    private DeviceRepository deviceRepository;
    @Autowired private ComponentRepository componentRepository;
    @Autowired private DeviceLogRepository deviceLogRepository;

    @Transactional
    public void syncEnvironment(HomeSyncRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy ESP32 trong nhà!"));

        // Cập nhật trạng thái Online
        device.setIsOnline(true);
        deviceRepository.save(device);

        // Lưu Log Nhiệt độ
        saveLog(device, "NHIET_DO", request.getTemperature().toString());
        // Lưu Log Độ ẩm
        saveLog(device, "DO_AM", request.getHumidity().toString());
    }

    @Transactional
    public void updateLight(LightCommandRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Thiết bị không tồn tại"));

        // Dùng cột doorStatus để lưu trạng thái đèn
        device.setDoorStatus(request.getCommand().equals("ON") ? "OPEN" : "CLOSED");
        deviceRepository.save(device);
    }

    public HomeDisplayResponse getDisplayAndLight(String mac) {
        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Device not found"));

        return HomeDisplayResponse.builder()
                .text(device.getCustomText())
                .lightStatus(device.getDoorStatus().equals("OPEN") ? "ON" : "OFF")
                .build();
    }

    private void saveLog(Device device, String compName, String value) {
        Component comp = componentRepository.findByNameAndDevice(compName, device)
                .orElseGet(() -> componentRepository.save(Component.builder()
                        .name(compName).device(device).type("SENSOR").build()));

        deviceLogRepository.save(DeviceLog.builder()
                .component(comp).dataValue(value).createdAt(LocalDateTime.now()).build());
    }
    // Thêm hàm này vào trong HomeService.java của bác
    @Transactional
    public void updateOledText(OledTextRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị để đổi text!"));

        // Cập nhật vào cột customText trong Entity Device
        device.setCustomText(request.getText());
        deviceRepository.save(device);
    }
}
