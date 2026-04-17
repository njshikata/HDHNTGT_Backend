package com.example.demo.chucnnang.esp32;

import com.example.demo.chucnnang.DataBanDau.DeviceSyncAllRequest;
import com.example.demo.chucnnang.esp32.BaoDong.EmergencyRequest;
import com.example.demo.chucnnang.esp32.Create_Device.DeviceRegistrationRequest;
import com.example.demo.chucnnang.esp32.LCD.DisplayConfigRequest;
import com.example.demo.chucnnang.esp32.SwictHT.AssetSecurityRequest;
import com.example.demo.chucnnang.esp32.coi.BuzzerSystemRequest;
import com.example.demo.chucnnang.esp32.door.DoorCommandRequest;
import com.example.demo.chucnnang.esp32.led.AlarmCommandRequest;
import com.example.demo.chucnnang.esp32.password.ChangePinRequest;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceExtraResponse;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceLogResponse;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceSnapshot;
import com.example.demo.enity.Device;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    @Autowired
    private DeviceService deviceService;
    @PostMapping("/sync")
    public ResponseEntity<String> receiveDataFromESP32(@RequestBody DeviceSyncRequest request) {
//        System.out.println("VIP LOG: Nhan du lieu tu ESP32 - MAC: " + request.getMacAddress());
        deviceService.handleDeviceSync(request);
        return ResponseEntity.ok("Backend da tiep nhan lich su!");
    }
    // Frontend gọi cái này để lấy trạng thái mới nhất của tất cả linh kiện
    @GetMapping("/latest/{macAddress}")
    public ResponseEntity<List<DeviceLogResponse>> getLatestStatus(@PathVariable String macAddress) {
        try {
            List<DeviceLogResponse> status = deviceService.getLatestStatus(macAddress);
            return ResponseEntity.ok(status);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
    // Frontend chỉ cần gọi 1 cái này là có đủ: Tên thiết bị, trạng thái Online, và mọi thông số linh kiện
    @GetMapping("/snapshot/{macAddress}")
    public ResponseEntity<DeviceSnapshot> getDeviceSnapshot(@PathVariable String macAddress) {
        try {
            DeviceSnapshot snapshot = deviceService.getDeviceSnapshot(macAddress);
            return ResponseEntity.ok(snapshot);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
    // Gọi cái này là ra ngay trạng thái của thiết bị vừa mới gửi dữ liệu xong
    @GetMapping("/latest-any")
    public ResponseEntity<DeviceSnapshot> getLatestAny() {
        try {
            return ResponseEntity.ok(deviceService.getGloballyLatestSnapshot());
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
    // --- API 3: CHO ESP32 VÀ FRONTEND XEM PASS HIỆN TẠI (GET) ---
    @GetMapping("/{macAddress}/password")
    public ResponseEntity<String> getDevicePassword(@PathVariable String macAddress) {
        return ResponseEntity.ok(deviceService.getDevicePin(macAddress));
    }

    // --- API 4: CHO FRONTEND ĐỔI PASS (PUT) ---
    @PutMapping("/password")
    public ResponseEntity<String> changeDevicePassword(@RequestBody ChangePinRequest request) {
        try {
            deviceService.changeDevicePin(request);
            return ResponseEntity.ok("Đổi mật khẩu thành công!");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage()); // Trả về lỗi (vd: Pass cũ sai)
        }
    }
    // --- API 5: LẤY CẤU HÌNH HIỂN THỊ ---
    @GetMapping("/{macAddress}/display")
    public ResponseEntity<Map<String, Object>> getDisplayConfig(@PathVariable String macAddress) {
        // Gọi qua Service thay vì gọi trực tiếp Repository
        return ResponseEntity.ok(deviceService.getDisplayConfig(macAddress));
    }

    // --- API 6: CẬP NHẬT MÀN HÌNH ---
    @PutMapping("/display")
    public ResponseEntity<String> updateDisplay(@RequestBody DisplayConfigRequest request) {
        // Thay vì dùng Map, hãy dùng đúng DTO DisplayConfigRequest để Spring tự map dữ liệu
        deviceService.updateDisplayConfig(request);
        return ResponseEntity.ok("LCD Updated!");
    }
    @PutMapping("/door-toggle")
    public ResponseEntity<String> toggleDoor(@RequestParam String macAddress) {
        String newStatus = deviceService.toggleDoor(macAddress); // Logic đảo trạng thái ở Service
        return ResponseEntity.ok("Cửa hiện tại: " + newStatus);
    }
    @GetMapping("/all")
    public ResponseEntity<List<DeviceSnapshot>> getAllDeviceSnapshots() {
        List<DeviceSnapshot> snapshots = deviceService.getAllSnapshots();
        return ResponseEntity.ok(snapshots);
    }
    // --- API 7: GỬI LỆNH ĐIỀU KHIỂN CỬA (RÕ RÀNG) ---
    @PutMapping("/door/command")
    public ResponseEntity<String> sendDoorCommand(@RequestBody DoorCommandRequest request) {
        try {
            String updatedCmd = deviceService.executeDoorCommand(request);
            return ResponseEntity.ok("Đã chốt lệnh cho ESP32: " + updatedCmd);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    // 2. THÊM HÀM MỚI ĐỂ XỬ LÝ LỆNH BẬT/TẮT ĐÈN 17
    // --- API 8: GỬI LỆNH ĐIỀU KHIỂN CÒI/ĐÈN BÁO ĐỘNG 17 ---
    @PutMapping("/alarm/command")
    public ResponseEntity<String> sendAlarmCommand(@RequestBody AlarmCommandRequest request) {
        try {
            String updatedCmd = deviceService.executeAlarmCommand(request);
            return ResponseEntity.ok("Đã chốt lệnh báo động cho ESP32: " + updatedCmd);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @GetMapping("/{macAddress}/extra")
    public ResponseEntity<DeviceExtraResponse> getExtra(
            @PathVariable String macAddress) {

        return ResponseEntity.ok(
                deviceService.getExtraInfo(macAddress)
        );
    }
    // --- API MỚI: CHỈ XỬ LÝ CÔNG TẮC HÀNH TRÌNH ---
    @PostMapping("/asset-sync")
    public ResponseEntity<String> syncAssetStatus(@RequestBody DeviceSyncRequest request) {
        // Tận dụng DeviceSyncRequest cũ hoặc tạo DTO mới như đã nói ở trên
        deviceService.handleAssetSync(request);
        return ResponseEntity.ok("Trạng thái tài sản đã cập nhật!");
    }
    // --- API LẤY RIÊNG TRẠNG THÁI TÀI SẢN (Dùng cho Frontend hiển thị Badge/Cảnh báo) ---
    // --- API RIÊNG BIỆT: CHỈ LẤY TRẠNG THÁI AN NINH TÀI SẢN ---
    @GetMapping("/asset-security/status/{macAddress}")
    public ResponseEntity<AssetSecurityRequest> getDedicatedAssetSecurity(@PathVariable String macAddress) {
        try {
            AssetSecurityRequest response = deviceService.getDedicatedAssetStatus(macAddress);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Trả về 404 nếu chưa có dữ liệu hoặc MAC sai
            return ResponseEntity.notFound().build();
        }
    }
    @PostMapping("/register")
    public ResponseEntity<?> registerManual(@RequestBody DeviceRegistrationRequest request) {
        try {
            Device newDevice = deviceService.registerNewDevice(request);
            return ResponseEntity.ok("Đã đăng ký thiết bị thành công: " + newDevice.getMacAddress());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    // THÊM API NÀY VÀO DEVICE CONTROLLER
    @PutMapping("/alarm-toggle")
    public ResponseEntity<String> toggleAlarm(@RequestParam String macAddress) {
        try {
            String newStatus = deviceService.toggleAlarm(macAddress);
            return ResponseEntity.ok("Còi báo động hiện tại: " + newStatus);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @PostMapping("/sync-all")
    public ResponseEntity<String> syncAllData(@RequestBody DeviceSyncAllRequest request) {
        deviceService.handleSyncAll(request);
        return ResponseEntity.ok("Backend: Đã cập nhật toàn bộ trạng thái!");
    }

    @PutMapping("/buzzer-system")
    public ResponseEntity<String> toggleBuzzerSystem(@RequestBody BuzzerSystemRequest request) {
        deviceService.updateBuzzerSystem(request);
        return ResponseEntity.ok("Hệ thống còi đã chuyển thành: " + (request.getEnabled() ? "BẬT" : "TẮT"));
    }
//    / API 1: Báo động xâm nhập (Motion)
    // --- TRONG DEVICE CONTROLLER ---

    // 1. App Flutter gọi cái này để Bật/Tắt quyền gửi Mail
    @PutMapping("/mail-settings/{mac}")
    public ResponseEntity<String> updateMailSettings(
            @PathVariable String mac,
            @RequestParam boolean intruder,
            @RequestParam boolean asset) {
        deviceService.updateMailFlags(mac, intruder, asset);
        return ResponseEntity.ok("Đã cập nhật cài đặt thông báo Email!");
    }

    // 2. ESP32 gọi khi PIR báo (Xâm nhập)
    @PostMapping("/intruder-alert/{mac}")
    public ResponseEntity<String> reportIntruder(@PathVariable String mac) {
        deviceService.handleSecurityMailLogic(mac, "INTRUDER");
        return ResponseEntity.ok("Intruder alert processed");
    }

    // 3. ESP32 gọi khi Công tắc hành trình báo (Mất trộm)
    @PostMapping("/asset-alert/{mac}")
    public ResponseEntity<String> reportTheft(@PathVariable String mac) {
        deviceService.handleSecurityMailLogic(mac, "ASSET");
        return ResponseEntity.ok("Theft alert processed");
    }
    // --- API MỚI: BẬT/TẮT CHẾ ĐỘ KHẨN CẤP ---
    @PutMapping("/emergency")
    public ResponseEntity<String> setEmergencyMode(@RequestBody EmergencyRequest request) {
        try {
            String newStatus = deviceService.setEmergencyMode(request.getMacAddress(), request.isEmergency());
            return ResponseEntity.ok("Chế độ khẩn cấp đã được " + (request.isEmergency() ? "BẬT" : "TẮT"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

}