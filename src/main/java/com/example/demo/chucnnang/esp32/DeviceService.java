package com.example.demo.chucnnang.esp32;
import com.example.demo.chucnnang.DataBanDau.DeviceSyncAllRequest;
import com.example.demo.chucnnang.esp32.Create_Device.DeviceRegistrationRequest;
import com.example.demo.chucnnang.esp32.LCD.DisplayConfigRequest;
import com.example.demo.chucnnang.esp32.SwictHT.AssetSecurityRequest;
import com.example.demo.chucnnang.esp32.coi.BuzzerSystemRequest;
import com.example.demo.chucnnang.esp32.door.DoorCommandRequest;
import com.example.demo.chucnnang.esp32.gmail.EmailService;
import com.example.demo.chucnnang.esp32.led.AlarmCommandRequest;
import com.example.demo.chucnnang.esp32.password.ChangePinRequest;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceExtraResponse;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceLogResponse;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceSnapshot;
import com.example.demo.enity.*;
import com.example.demo.repository.*;
import jakarta.persistence.Column;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    @Autowired private DeviceRepository deviceRepository;
    @Autowired private ComponentRepository componentRepository;
    @Autowired private DeviceLogRepository deviceLogRepository;
    @Autowired private EmailService emailService;
    private Map<String, LocalDateTime> lockUntilMap = new HashMap<>(); // Lưu thời gian mở khóa
    // Map tạm để lưu số lần nhập sai: Key = MacAddress, Value = Số lần sai
    private Map<String, Integer> failedAttemptsMap = new HashMap<>();
    @Transactional
    public void handleDeviceSync(DeviceSyncRequest request) {
        // 1. Tìm hoặc Tự động tạo thiết bị
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseGet(() -> {
                    Device newDevice = Device.builder()
                            .macAddress(request.getMacAddress())
                            .deviceName("Thiết bị mới - " + request.getMacAddress())
                            .isOnline(true)
                            .isCustomTextMode(false)                // <-- Đã thêm
                            .customText("Hoc Vien Ky Thuat Mat Ma") // <-- Đã thêm
                            .doorStatus("CLOSED")                   // <-- Đã thêm
                            .alarmStatus("OFF")                     // <-- Đã thêm
                            .securityPin("123456")                  // <-- Đã thêm
                            .build();
                    return deviceRepository.save(newDevice);
                });

        // 2. Tìm hoặc Tự động tạo linh kiện
        Component component = componentRepository.findByNameAndDevice(request.getComponentName(), device)
                .orElseGet(() -> {
                    Component newComp = Component.builder()
                            .name(request.getComponentName())
                            .device(device)
                            .type(Boolean.TRUE.equals(request.getIsAlarm()) ? "SENSOR" : "ACTUATOR")
                            .build();
                    return componentRepository.save(newComp);
                });

        // 3. Cập nhật trạng thái Online
        device.setIsOnline(true);

        // 4. Logic báo động: Nếu ESP32 gửi tín hiệu Alarm (Lửa/Gas/Rung/Trộm)
        if (Boolean.TRUE.equals(request.getIsAlarm())) {
            device.setAlarmStatus("ON");
            // Bạn có thể mở comment dòng dưới nếu đã cấu hình EmailService
            // emailService.sendSecurityAlert(request.getMacAddress());
        }

        // Lưu thay đổi của Device (Online status, Alarm status)
        deviceRepository.save(device);

        // 5. LƯU LOG VÀO LỊCH SỬ (Chỉ làm 1 lần ở đây)
        DeviceLog logEntry = DeviceLog.builder()
                .component(component)
                .dataValue(request.getValue())
                .statusMsg(request.getStatusMsg())
                .isAlarm(request.getIsAlarm())
                .createdAt(LocalDateTime.now())
                .build();

        deviceLogRepository.save(logEntry);
    }
    public List<DeviceLogResponse> getLatestStatus(String macAddress) {
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Không thấy thiết bị!"));

        return device.getComponents().stream().map(comp -> {
            DeviceLog latestLog = deviceLogRepository.findFirstByComponentOrderByCreatedAtDesc(comp)
                    .orElse(new DeviceLog()); // Trả về trống nếu chưa có log

            return new DeviceLogResponse(
                    comp.getName(),
                    latestLog.getDataValue(),
                    latestLog.getCreatedAt(),
                    latestLog.getIsAlarm()
            );
        }).toList();
    }
    public DeviceSnapshot getDeviceSnapshot(String macAddress) {
        // Tìm thiết bị
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị: " + macAddress));

        // Hàm này lôi TẤT CẢ cảm biến ra (Lửa, Gas, PIR, IR, Rung, Công tắc hành trình...)
        List<DeviceLogResponse> latestLogs = getLatestStatus(macAddress);

        // Đóng gói ĐẦY ĐỦ tất cả linh kiện trả về cho Frontend
        return DeviceSnapshot.builder()
                .macAddress(device.getMacAddress())
                .deviceName(device.getDeviceName())
                .isOnline(device.getIsOnline())

                // --- BỔ SUNG LẤY THÊM LCD, CỬA, CÒI ---
                .doorStatus(device.getDoorStatus() != null ? device.getDoorStatus() : "CLOSED")
                .alarmStatus(device.getAlarmStatus() != null ? device.getAlarmStatus() : "OFF")
                .lcdText(device.getCustomText())

                .lastSync(LocalDateTime.now())
                .components(latestLogs) // Nhét đống cảm biến vào đây
                .build();
    }
    public DeviceSnapshot getGloballyLatestSnapshot() {
        // 1. Tìm bản tin mới nhất vừa được lưu vào DB
        DeviceLog globalLatest = deviceLogRepository.findFirstByOrderByCreatedAtDesc()
                .orElseThrow(() -> new RuntimeException("Chưa có bất kỳ dữ liệu nào được gửi lên!"));

        // 2. Từ bản tin đó, lấy ra MAC Address của thiết bị sở hữu nó
        String macAddress = globalLatest.getComponent().getDevice().getMacAddress();

        // 3. Tận dụng hàm Snapshot bạn đã có để trả về kết quả
        return getDeviceSnapshot(macAddress);
    }
    // 1. LẤY MẬT KHẨU (Cho ESP32 và Frontend)
    public String getDevicePin(String macAddress) {
        // Nếu đang bị khóa, trả về một mã không bao giờ khớp (để khóa cứng phần cứng)
        if (isDeviceLocked(macAddress)) {
            return "SYSTEM_LOCKED_BY_SECURITY_THREAT_@#!";
        }

        return deviceRepository.findByMacAddress(macAddress)
                .map(dev -> {
                    if (dev.getSecurityPin() == null || dev.getSecurityPin().isEmpty()) {
                        return "123456";
                    }
                    return dev.getSecurityPin();
                })
                .orElse("123456");
    }

    // 2. ĐỔI MẬT KHẨU (Cho Frontend Web/App)
    @Transactional
    public void changeDevicePin(ChangePinRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        // Lấy mật khẩu hiện tại trong DB, nếu null thì coi như là chuỗi rỗng ""
        String currentPinInDb = (device.getSecurityPin() == null) ? "" : device.getSecurityPin();

        // Chuẩn hóa mật khẩu cũ gửi lên từ Request (null -> "")
        String oldPinRequest = (request.getOldPin() == null) ? "" : request.getOldPin();

        // --- LOGIC FIX: Check pass cũ ---
        // Cho phép đổi nếu khớp pass cũ HOẶC nếu DB đang trống và request gửi lên cũng trống
        if (!currentPinInDb.equals(oldPinRequest)) {
            throw new RuntimeException("Mật khẩu cũ không chính xác!");
        }

        // Check pass mới phải đúng 6 chữ số
        if (request.getNewPin() == null || request.getNewPin().length() != 6 || !request.getNewPin().matches("\\d+")) {
            throw new RuntimeException("Mật khẩu mới phải là chuỗi đúng 6 chữ số!");
        }

        // Lưu pass mới
        device.setSecurityPin(request.getNewPin());
        deviceRepository.save(device);
    }
    // 1. Lấy cấu hình hiển thị (Dùng Map hoặc DTO)
    // Hàm lấy cấu hình hiển thị
    // 1. SỬA HÀM getDisplayConfig ĐỂ TRẢ VỀ THÊM alarmStatus
    public Map<String, Object> getDisplayConfig(String macAddress) {
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Device not found"));

        Map<String, Object> map = new HashMap<>();

        // Nếu bị khóa, ép trạng thái hiển thị là CLOSED để ESP32 đóng chốt ngay lập tức
        String status = isDeviceLocked(macAddress) ? "CMD_DOOR_CLOSE" : device.getDoorStatus();

        map.put("isCustomMode", device.getIsCustomTextMode());
        map.put("text", isDeviceLocked(macAddress) ? "SYSTEM LOCKED!" : device.getCustomText());
        map.put("doorStatus", status != null ? status : "CMD_DOOR_CLOSE");
        map.put("alarmStatus", device.getAlarmStatus() != null ? device.getAlarmStatus() : "OFF");
// 🔥 SỬA DÒNG NÀY: Nếu trong DB bị null thì coi như là true (Bật)
        map.put("buzzerEnabled", device.getIsBuzzerEnabled() != null ? device.getIsBuzzerEnabled() : true);
        return map;
    }

    // 2. THÊM HÀM MỚI ĐỂ XỬ LÝ LỆNH BẬT/TẮT ĐÈN 17
    @Transactional
    public String executeAlarmCommand(AlarmCommandRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        String cmd = request.getCommand();
        // Chỉ chấp nhận 2 lệnh ON hoặc OFF
        if ("ON".equals(cmd) || "OFF".equals(cmd)) {
            device.setAlarmStatus(cmd);
            deviceRepository.save(device);
            return cmd;
        } else {
            throw new RuntimeException("Lệnh không hợp lệ! Chỉ dùng ON hoặc OFF");
        }
    }

    // Hàm cập nhật (Phải nhận vào DisplayConfigRequest)
    @Transactional
    public void updateDisplayConfig(DisplayConfigRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Device not found"));

        // Cập nhật các trường
        device.setIsCustomTextMode(request.getIsCustomMode());
        if(request.getText() != null) {
            device.setCustomText(request.getText());
        }

        deviceRepository.save(device);
    }
    @Transactional
    public String toggleDoor(String macAddress) {
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Device not found"));

        // Đảo ngược trạng thái
        String nextStatus = device.getDoorStatus().equals("OPEN") ? "CLOSED" : "OPEN";
        device.setDoorStatus(nextStatus);
        deviceRepository.save(device);
        return nextStatus;
    }
    public List<DeviceSnapshot> getAllSnapshots() {
        // Lấy tất cả thiết bị từ DB và biến mỗi cái thành 1 Snapshot
        return deviceRepository.findAll().stream()
                .map(device -> getDeviceSnapshot(device.getMacAddress()))
                .toList();
    }
    // 1. SỬA HÀM NÀY: Trả về đầy đủ cấu hình cho ESP32

    // Thêm Map này vào đầu DeviceService


    @Transactional
    public String executeDoorCommand(DoorCommandRequest request) {
        String mac = request.getMacAddress();

        // KIỂM TRA KHÓA TỔNG (Áp dụng cho mọi lệnh liên quan đến cửa)
        if (isDeviceLocked(mac)) {
            LocalDateTime lockUntil = lockUntilMap.get(mac);
            long secondsLeft = java.time.Duration.between(LocalDateTime.now(), lockUntil).getSeconds();
            throw new RuntimeException("HỆ THỐNG ĐANG KHÓA CỨNG! Còn " + (secondsLeft / 60) + " phút " + (secondsLeft % 60) + " giây.");
        }

        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        String cmd = request.getCommand();

        // KIỂM TRA MẬT KHẨU KHI MỞ
        if ("CMD_DOOR_OPEN".equals(cmd)) {
            String correctPin = (device.getSecurityPin() == null) ? "123456" : device.getSecurityPin();

            if (!correctPin.equals(request.getPassword())) {
                int attempts = failedAttemptsMap.getOrDefault(mac, 0) + 1;
                failedAttemptsMap.put(mac, attempts);

                if (attempts >= 3) {
                    lockUntilMap.put(mac, LocalDateTime.now().plusMinutes(5));
                    failedAttemptsMap.put(mac, 0);

                    try {
                        emailService.sendSecurityAlert(mac);
                    } catch (Exception e) {
                        System.err.println("Lỗi gửi mail: " + e.getMessage());
                    }

                    device.setAlarmStatus("ON");
                    deviceRepository.save(device);
                    throw new RuntimeException("SAI 3 LẦN: ĐÃ KHÓA TOÀN BỘ CỬA (THẺ TỪ/BÀN PHÍM/APP) TRONG 5 PHÚT!");
                }
                throw new RuntimeException("Mật khẩu sai! Còn " + (3 - attempts) + " lần thử.");
            }
            failedAttemptsMap.put(mac, 0);
        }

        // THỰC THI
        if ("CMD_DOOR_OPEN".equals(cmd) || "CMD_DOOR_CLOSE".equals(cmd)) {
            device.setDoorStatus(cmd);
            deviceRepository.save(device);
            return cmd;
        }
        throw new RuntimeException("Lệnh không hợp lệ!");
    }
    public DeviceExtraResponse getExtraInfo(String mac) {

        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy device"));

        // 🔥 Lấy trực tiếp từ DB (KHÔNG cần log)
        String alarm = device.getAlarmStatus() != null ? device.getAlarmStatus() : "OFF";

        String lcd1 = "";
        String lcd2 = "";

        String text = device.getCustomText();

        if (text != null) {
            if (text.contains("|")) {
                String[] arr = text.split("\\|");
                lcd1 = arr.length > 0 ? arr[0] : "";
                lcd2 = arr.length > 1 ? arr[1] : "";
            } else {
                lcd1 = text;
            }
        }

        return DeviceExtraResponse.builder()
                .macAddress(mac)
                .alarmStatus(alarm)
                .lcdLine1(lcd1)
                .lcdLine2(lcd2)
                .build();
    }
    @Transactional
    public void handleAssetSync(DeviceSyncRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị"));

        // 1. Tìm/Tạo linh kiện tên là "ASSET_SWITCH"
        Component component = componentRepository.findByNameAndDevice("ASSET_SWITCH", device)
                .orElseGet(() -> componentRepository.save(Component.builder()
                        .name("ASSET_SWITCH")
                        .device(device)
                        .type("SENSOR")
                        .build()));

        // 2. Lưu log sự kiện
        DeviceLog log = DeviceLog.builder()
                .component(component)
                .dataValue(request.getValue()) // "SECURED" hoặc "STOLEN!!!"
                .isAlarm(request.getIsAlarm())
                .createdAt(LocalDateTime.now())
                .build();
        deviceLogRepository.save(log);

        // 3. LOGIC ĐẶC BIỆT: Nếu mất trộm, tự động kích hoạt AlarmStatus trong DB
        if (Boolean.TRUE.equals(request.getIsAlarm())) {
            device.setAlarmStatus("ON");
            deviceRepository.save(device);
        }
    }
    @Transactional(readOnly = true)
    public AssetSecurityRequest getDedicatedAssetStatus(String macAddress) {
        // 1. Lấy thông tin thiết bị
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị: " + macAddress));

        // 2. Tìm linh kiện chuyên biệt ASSET_SWITCH
        Component component = componentRepository.findByNameAndDevice("ASSET_SWITCH", device)
                .orElseThrow(() -> new RuntimeException("Linh kiện ASSET_SWITCH chưa được khởi tạo"));

        // 3. Lấy bản tin log mới nhất của linh kiện này
        DeviceLog latestLog = deviceLogRepository.findFirstByComponentOrderByCreatedAtDesc(component)
                .orElse(new DeviceLog());

        // 4. Trả về DTO riêng biệt
        return AssetSecurityRequest.builder()
                .macAddress(macAddress)
                .assetStatus(latestLog.getDataValue() != null ? latestLog.getDataValue() : "UNKNOWN")
                .alertActive("ON".equals(device.getAlarmStatus()))
                .timestamp(latestLog.getCreatedAt() != null ? latestLog.getCreatedAt().toString() : "N/A")
                .build();
    }
    private boolean isDeviceLocked(String mac) {
        LocalDateTime lockUntil = lockUntilMap.get(mac);
        return lockUntil != null && LocalDateTime.now().isBefore(lockUntil);
    }
    @Transactional
    public Device registerNewDevice(DeviceRegistrationRequest request) {
        // Kiểm tra xem MAC đã tồn tại chưa để tránh trùng lặp
        if (deviceRepository.findByMacAddress(request.getMacAddress()).isPresent()) {
            throw new RuntimeException("Thiết bị với mã MAC này đã tồn tại trong hệ thống!");
        }

        // Tạo đối tượng Device mới với các giá trị mặc định
        Device device = Device.builder()
                .macAddress(request.getMacAddress())
                .deviceName(request.getDeviceName() != null ? request.getDeviceName() : "Thiết bị ESP32")
                .isOnline(false) // Mới đăng ký nên chưa Online
                .securityPin("123456") // Mật khẩu mặc định
                .isCustomTextMode(false)
                .customText("Hoc Vien Ky Thuat Mat Ma")
                .doorStatus("CLOSED")
                .alarmStatus("OFF")
                .build();

        return deviceRepository.save(device);
    }
    // THÊM HÀM NÀY VÀO DEVICE SERVICE
    @Transactional
    public String toggleAlarm(String macAddress) {
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        // Kiểm tra xem còi đang ON hay OFF, rồi đảo ngược lại
        String currentStatus = device.getAlarmStatus() == null ? "OFF" : device.getAlarmStatus();
        String nextStatus = currentStatus.equals("ON") ? "OFF" : "ON";

        device.setAlarmStatus(nextStatus);
        deviceRepository.save(device);

        return nextStatus;
    }
    @Transactional
    public void handleSyncAll(DeviceSyncAllRequest request) {
        // 1. Tìm hoặc tạo thiết bị (Code cũ của bác)
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseGet(() -> deviceRepository.save(Device.builder()
                        .macAddress(request.getMacAddress())
                        .deviceName("Hệ thống An ninh Pro")
                        .securityPin("123456")
                        .isOnline(true)
                        .build()));

        // 2. Cập nhật trạng thái tổng quát
        device.setIsOnline(true);
        if (Boolean.TRUE.equals(request.getIsLocalAlarm())) {
            device.setAlarmStatus("ON");
        } else {
            device.setAlarmStatus("OFF");
        }
        deviceRepository.save(device);

        // 3. Lưu Log chi tiết (Code cũ của bác)
        saveComponentLog(device, "CAM_BIEN_LUA", request.getFire().toString(), request.getFire() < 500);
        saveComponentLog(device, "CAM_BIEN_GAS", request.getGas().toString(), request.getGas() > 3500);
        saveComponentLog(device, "CHUYEN_DONG_PIR", request.getMotion(), "YES".equals(request.getMotion()));
        saveComponentLog(device, "HANG_RAO_IR", request.getIr_blocked(), "YES".equals(request.getIr_blocked()));
        saveComponentLog(device, "RUNG_LAC", request.getVibration(), "YES".equals(request.getVibration()));
        saveComponentLog(device, "BAO_VE_TAI_SAN", request.getAsset(), "STOLEN!!!".equals(request.getAsset()));
        saveComponentLog(device, "TRANG_THAI_CUA", request.getDoor(), "OPEN".equals(request.getDoor()));

        // 🔥 ĐÂY - KHÚC NÀY LÀ KHÚC "KÍCH NỔ" GỬI MAIL ĐÂY BÁC:

        // Nếu có chuyển động PIR
        if ("YES".equals(request.getMotion())) {
            this.handleSecurityMailLogic(request.getMacAddress(), "INTRUDER");
        }

        // Nếu có báo động mất trộm Asset
        if ("STOLEN!!!".equals(request.getAsset())) {
            this.handleSecurityMailLogic(request.getMacAddress(), "ASSET");
        }
    }

    // Hàm phụ trợ lưu log
    private void saveComponentLog(Device device, String name, String val, boolean alarm) {
        Component comp = componentRepository.findByNameAndDevice(name, device)
                .orElseGet(() -> componentRepository.save(Component.builder().name(name).device(device).type("SENSOR").build()));

        deviceLogRepository.save(DeviceLog.builder()
                .component(comp).dataValue(val).isAlarm(alarm).createdAt(LocalDateTime.now()).build());
    }
    @Transactional
    public void updateBuzzerSystem(BuzzerSystemRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị"));

        device.setIsBuzzerEnabled(request.getEnabled());
        deviceRepository.save(device);
    }


    // Thêm Map này vào đầu DeviceService
    // --- TRONG DEVICE SERVICE ---

    // 1. Map lưu mốc thời gian gửi mail cuối (Key: Mac_Type)
    private Map<String, LocalDateTime> lastEmailSentMap = new HashMap<>();

    @Transactional
    public void handleSecurityMailLogic(String mac, String type) {
        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Device not found"));

        // 2. Kiểm tra cờ cấp phép từ Database
        boolean isAllowed = "INTRUDER".equals(type)
                ? (device.getIsIntruderMailEnabled() != null && device.getIsIntruderMailEnabled())
                : (device.getIsAssetMailEnabled() != null && device.getIsAssetMailEnabled());

        if (!isAllowed) return; // Nếu cờ đang false thì thoát luôn

        // 3. Kiểm tra chu kỳ 2 phút (Cooldown)
        String key = mac + "_" + type;
        LocalDateTime lastSent = lastEmailSentMap.get(key);
        if (lastSent != null && LocalDateTime.now().isBefore(lastSent.plusMinutes(2))) {
            return; // Chưa đủ 2 phút kể từ lần gửi trước
        }

        // 4. Lấy Snapshot hiện tại của thiết bị (Tận dụng hàm bác đã có)
        DeviceSnapshot snapshot = getDeviceSnapshot(mac);

        // 5. Soạn nội dung báo cáo chi tiết
        StringBuilder report = new StringBuilder();
        report.append("--- BÁO CÁO CHI TIẾT THIẾT BỊ ---\n");
        report.append("📍 Tên: ").append(snapshot.getDeviceName()).append("\n");
        report.append("🚪 Trạng thái cửa: ").append(snapshot.getDoorStatus()).append("\n");
        report.append("📢 Còi báo động: ").append(snapshot.getAlarmStatus()).append("\n");
        report.append("📶 Trạng thái: ").append(snapshot.getIsOnline() ? "ONLINE" : "OFFLINE").append("\n");
        report.append("\n--- CHI TIẾT CẢM BIẾN ---\n");

        for (var comp : snapshot.getComponents()) {
            report.append("• ").append(comp.getComponentName())
                    .append(": ").append(comp.getLatestValue()).append("\n");
        }

        // 6. Gửi Mail
        String subject = "INTRUDER".equals(type) ? "⚠️ CẢNH BÁO XÂM NHẬP" : "🚨 CẢNH BÁO MẤT TRỘM";
        String alertMsg = "INTRUDER".equals(type)
                ? "Phát hiện có người di chuyển trong khu vực bảo vệ!"
                : "Phát hiện tài sản quan trọng đã bị di dời!";

        emailService.sendDetailedSecurityAlert(mac, subject, alertMsg, report.toString());

        // 7. Cập nhật mốc thời gian vừa gửi thành công
        lastEmailSentMap.put(key, LocalDateTime.now());
    }

    // 7. Thêm hàm để App Flutter Bật/Tắt cờ gửi mail
    @Transactional
    public void updateMailFlags(String mac, boolean intruder, boolean asset) {
        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Device not found"));
        device.setIsIntruderMailEnabled(intruder);
        device.setIsAssetMailEnabled(asset);
        deviceRepository.save(device);
    }
}
