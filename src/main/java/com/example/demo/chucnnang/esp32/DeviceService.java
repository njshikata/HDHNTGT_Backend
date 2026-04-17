package com.example.demo.chucnnang.esp32;
import com.example.demo.chucnnang.DataBanDau.DeviceSyncAllRequest;
import com.example.demo.chucnnang.admin.AdminService;
import com.example.demo.chucnnang.esp32.Create_Device.DeviceRegistrationRequest;
import com.example.demo.chucnnang.esp32.LCD.DisplayConfigRequest;
import com.example.demo.chucnnang.esp32.SwictHT.AssetSecurityRequest;
import com.example.demo.chucnnang.esp32.bamMK.SecurityUtils;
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
    @Autowired private AdminService adminService;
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
        String macAddress = globalLatest.getComponent().getDevice().getMacAddress();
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
    @Transactional
    public void changeDevicePin(ChangePinRequest request) {
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        String currentPinInDb = (device.getSecurityPin() == null) ? "" : device.getSecurityPin();

        // Băm pass cũ từ request để so sánh với pass đã băm trong DB
        // (Giả sử Frontend gửi pass thô, nếu Frontend gửi pass đã băm thì bỏ hàm băm này đi)
        String hashedOldPinRequest = SecurityUtils.hashSHA256(request.getOldPin());

        if (!currentPinInDb.equals(hashedOldPinRequest)) {
            throw new RuntimeException("Mật khẩu cũ không chính xác!");
        }

        // Kiểm tra định dạng pass mới (trước khi băm)
        if (request.getNewPin() == null || request.getNewPin().length() != 6) {
            throw new RuntimeException("Mật khẩu mới phải đúng 6 ký tự!");
        }

        // BĂM MẬT KHẨU MỚI TRƯỚC KHI LƯU
        String hashedNewPin = SecurityUtils.hashSHA256(request.getNewPin());
        device.setSecurityPin(hashedNewPin);

        deviceRepository.save(device);
    }
    // 1. Lấy cấu hình hiển thị (Dùng Map hoặc DTO)
    // Hàm lấy cấu hình hiển thị
    // 1. SỬA HÀM getDisplayConfig ĐỂ TRẢ VỀ THÊM alarmStatus
    public Map<String, Object> getDisplayConfig(String macAddress) {
        // 1. TÌM HOẶC TỰ ĐỘNG ĐĂNG KÝ THIẾT BỊ MỚI
        Device device = deviceRepository.findByMacAddress(macAddress).orElseGet(() -> {
            System.out.println("Phát hiện MAC mới: " + macAddress + ". Đang tự động đăng ký...");
            Device newDevice = new Device();
            newDevice.setMacAddress(macAddress);
            newDevice.setDeviceName("Khóa cửa ACT"); // Hoặc tên gì bạn thích
            newDevice.setSecurityPin(SecurityUtils.hashSHA256("123456")); // Băm sẵn pass mặc định
            newDevice.setIsOnline(true);
            newDevice.setIsBuzzerEnabled(true);
            newDevice.setDoorStatus("CLOSED");
            newDevice.setAlarmStatus("OFF");
            newDevice.setCustomText("ACT SMART HOME");

            // Lưu thẳng vào DB và trả về
            return deviceRepository.save(newDevice);
        });

        // 2. LOGIC LẤY DỮ LIỆU CŨ CỦA BẠN (Giữ nguyên)
        Map<String, Object> map = new HashMap<>();

        // Nếu bị khóa, ép trạng thái hiển thị là CLOSED để ESP32 đóng chốt ngay lập tức
        String status = isDeviceLocked(macAddress) ? "CMD_DOOR_CLOSE" : device.getDoorStatus();

        map.put("isCustomMode", device.getIsCustomTextMode());
        map.put("text", isDeviceLocked(macAddress) ? "SYSTEM LOCKED!" : device.getCustomText());
        map.put("doorStatus", status != null ? status : "CMD_DOOR_CLOSE");
        map.put("alarmStatus", device.getAlarmStatus() != null ? device.getAlarmStatus() : "OFF");
        // 🔥 SỬA DÒNG NÀY: Nếu trong DB bị null thì coi như là true (Bật)
        map.put("buzzerEnabled", device.getIsBuzzerEnabled() != null ? device.getIsBuzzerEnabled() : true);

        // 🔥 BẠN THÊM ĐÚNG DÒNG NÀY VÀO TRƯỚC LÚC RETURN NHÉ:
        map.put("doorHash", device.getSecurityPin());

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
    @Transactional
    public String executeDoorCommand(DoorCommandRequest request) {
        String mac = request.getMacAddress();

        // 1. KIỂM TRA KHÓA TỔNG
        if (isDeviceLocked(mac)) {
            LocalDateTime lockUntil = lockUntilMap.get(mac);
            long secondsLeft = java.time.Duration.between(LocalDateTime.now(), lockUntil).getSeconds();
            throw new RuntimeException("HỆ THỐNG ĐANG KHÓA CỨNG! Còn " + (secondsLeft / 60) + " phút " + (secondsLeft % 60) + " giây.");
        }

        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        String cmd = request.getCommand();

        if ("CMD_DOOR_OPEN".equals(cmd)) {
            String correctHashedPin = (device.getSecurityPin() == null)
                    ? SecurityUtils.hashSHA256("123456")
                    : device.getSecurityPin();

            String inputHashedPin = SecurityUtils.hashSHA256(request.getPassword());

            if (!correctHashedPin.equals(inputHashedPin)) {
                int attempts = failedAttemptsMap.getOrDefault(mac, 0) + 1;
                failedAttemptsMap.put(mac, attempts);

                if (attempts >= 3) {
                    lockUntilMap.put(mac, LocalDateTime.now().plusMinutes(5)); // Khóa 5 phút
                    failedAttemptsMap.put(mac, 0);
                    device.setAlarmStatus("ON");
                    deviceRepository.save(device);

                    // 🔥 GỌI HÀM GỬI MAIL CHUYÊN NGHIỆP TẠI ĐÂY
                    this.handleSecurityMailLogic(mac, "DOOR"); // Loại "DOOR"

                    throw new RuntimeException("SAI 3 LẦN: KHÓA HỆ THỐNG 5 PHÚT!");
                }
                throw new RuntimeException("Mật khẩu sai! Còn " + (3 - attempts) + " lần thử.");
            }
            failedAttemptsMap.put(mac, 0);
        }

        // Thực thi lệnh OPEN/CLOSE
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
        // 1. TÌM HOẶC TỰ ĐỘNG ĐĂNG KÝ THIẾT BỊ MỚI
        Device device = deviceRepository.findByMacAddress(request.getMacAddress())
                .orElseGet(() -> {
                    String shortMac = request.getMacAddress().length() >= 12
                            ? request.getMacAddress().substring(12)
                            : request.getMacAddress();

                    // Tự động phân loại Tên thiết bị dựa vào dữ liệu gửi lên
                    String autoName = request.getDoor() != null
                            ? "Node_AnNinh_" + shortMac
                            : "Node_BaoChay_" + shortMac;

                    Device newDevice = Device.builder()
                            .macAddress(request.getMacAddress())
                            .deviceName(autoName)
                            .isOnline(true)
                            .isCustomTextMode(false)
                            .customText("Hệ Thống Sẵn Sàng")
                            .doorStatus("CLOSED")
                            .alarmStatus("OFF")
                            .securityPin(SecurityUtils.hashSHA256("123456"))
                            .isBuzzerEnabled(true)
                            .isIntruderMailEnabled(true)
                            .isAssetMailEnabled(true)
                            .build();
                    return deviceRepository.save(newDevice);
                });

        // 2. CẬP NHẬT TRẠNG THÁI CHUNG CỦA THIẾT BỊ
        device.setIsOnline(true);
        device.setAlarmStatus(Boolean.TRUE.equals(request.getIsLocalAlarm()) ? "ON" : "OFF");

        if (request.getDoor() != null) {
            device.setDoorStatus(request.getDoor());
        }
        deviceRepository.save(device);

        // ====================================================================
        // 3. ĐĂNG KÝ VÀ CẬP NHẬT LINH KIỆN (CHỈ TẠO KHI CÓ DỮ LIỆU GỬI LÊN)
        // ====================================================================

        // --- MẠCH 2 (ESP2): HỆ THỐNG BÁO CHÁY & MÔI TRƯỜNG ---
        if (request.getFire() != null) {
            saveComponentLog(device, "CAM_BIEN_LUA", String.valueOf(request.getFire()), request.getFire() < 500);
            if (request.getFire() < 500) {
                this.handleSecurityMailLogic(request.getMacAddress(), "FIRE_ALERT");
            }
        }
        if (request.getGas() != null) {
            saveComponentLog(device, "CAM_BIEN_GAS", String.valueOf(request.getGas()), request.getGas() > 3000);
        }
        if (request.getTemp() != null) {
            saveComponentLog(device, "NHIET_DO", String.valueOf(request.getTemp()), request.getTemp() > 50.0);
        }
        if (request.getHumi() != null) {
            saveComponentLog(device, "DO_AM", String.valueOf(request.getHumi()), false);
        }
        if (request.getLight() != null) {
            // Ghi nhận trạng thái bóng đèn trắng của ESP2
            saveComponentLog(device, "BONG_DEN_TRANG", request.getLight(), false);
        }

        // --- MẠCH 1 (ESP1): HỆ THỐNG KHÓA CỬA & AN NINH ---
        if (request.getMotion() != null) {
            // 🔥 XỬ LÝ CẢM BIẾN CHUYỂN ĐỘNG Ở ĐÂY
            boolean isMotion = "YES".equals(request.getMotion());
            saveComponentLog(device, "CHUYEN_DONG_PIR", request.getMotion(), isMotion);
            if (isMotion) {
                this.handleSecurityMailLogic(request.getMacAddress(), "INTRUDER");
            }
        }
        // Lưu ý: Đã đổi getIr_blocked() thành getIrBlocked() theo chuẩn DTO mới
        if (request.getIrBlocked() != null) {
            saveComponentLog(device, "HANG_RAO_IR", request.getIrBlocked(), "YES".equals(request.getIrBlocked()));
        }
        if (request.getVibration() != null) {
            saveComponentLog(device, "RUNG_LAC", request.getVibration(), "YES".equals(request.getVibration()));
        }
        if (request.getAsset() != null) {
            boolean isStolen = "STOLEN!!!".equals(request.getAsset());
            saveComponentLog(device, "BAO_VE_TAI_SAN", request.getAsset(), isStolen);
            if (isStolen) {
                this.handleSecurityMailLogic(request.getMacAddress(), "ASSET");
            }
        }
    }

    /**
     * Hàm phụ trợ: Tự động tìm hoặc tạo Linh kiện (Component) sau đó lưu Log
     */
    private void saveComponentLog(Device device, String name, String val, boolean alarm) {
        // Tự động đăng ký linh kiện vào bảng Component nếu chưa tồn tại cho Device này
        Component comp = componentRepository.findByNameAndDevice(name, device)
                .orElseGet(() -> componentRepository.save(
                        Component.builder().name(name).device(device).type("SENSOR").build()
                ));

        // Lưu lịch sử trạng thái
        deviceLogRepository.save(DeviceLog.builder()
                .component(comp)
                .dataValue(val)
                .isAlarm(alarm)
                .createdAt(LocalDateTime.now())
                .build());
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
        // 1. Lấy danh sách những người được Admin cấp quyền "đúng loại"
        List<String> recipients = adminService.getRecipientsByPermission(type);
        if (recipients.isEmpty()) return;

        // 2. Tùy chỉnh Cooldown cho từng loại
        // "DOOR" thì cooldown 5 phút cho khớp thời gian khóa, còn "PIR/ASSET" thì 2 phút
        int cooldownMinutes = "DOOR".equals(type) ? 5 : 2;

        String key = mac + "_" + type;
        if (lastEmailSentMap.containsKey(key) &&
                LocalDateTime.now().isBefore(lastEmailSentMap.get(key).plusMinutes(cooldownMinutes))) {
            return;
        }

        // 3. Soạn 3 loại nội dung khác nhau (Đúng ý bác nhé)
        String subject = "";
        String alertMsg = "";

        if ("INTRUDER".equals(type)) {
            subject = "⚠️ CẢNH BÁO: PHÁT HIỆN NGƯỜI LẠ";
            alertMsg = "Cảm biến PIR phát hiện có người trong khu vực bảo vệ!";
        } else if ("ASSET".equals(type)) {
            subject = "🚨 CẢNH BÁO: MẤT TRỘM TÀI SẢN";
            alertMsg = "Công tắc hành trình báo động: Đồ vật đã bị di chuyển!";
        } else if ("DOOR".equals(type)) {
            subject = "🔒 CẢNH BÁO: HỆ THỐNG CỬA BỊ KHÓA";
            alertMsg = "Nhập sai mật khẩu quá 3 lần. Hệ thống đã tự động khóa 5 phút để bảo mật.";
        }

        // 4. Gửi Mail
        DeviceSnapshot snapshot = getDeviceSnapshot(mac);
        String body = "🔔 HỆ THỐNG AN NINH SMART HOME\n"
                + "----------------------------\n"
                + alertMsg + "\n"
                + "Thiết bị: " + snapshot.getDeviceName() + "\n"
                + "Thời gian: " + LocalDateTime.now() + "\n"
                + "----------------------------\n"
                + "Vui lòng trực tiếp hiện trường.";

        emailService.sendListEmail(recipients, subject, body);
        lastEmailSentMap.put(key, LocalDateTime.now());
    }
    @Transactional
    public void updateMailFlags(String mac, boolean intruder, boolean asset) {
        Device device = deviceRepository.findByMacAddress(mac)
                .orElseThrow(() -> new RuntimeException("Device not found"));
        device.setIsIntruderMailEnabled(intruder);
        device.setIsAssetMailEnabled(asset);
        deviceRepository.save(device);
    }
    // THÊM: Xử lý Bật/Tắt chế độ khẩn cấp từ Server
    @Transactional
    public String setEmergencyMode(String macAddress, boolean isEmergency) {
        Device device = deviceRepository.findByMacAddress(macAddress)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thiết bị!"));

        // isEmergency = true -> "ON" (Bật khẩn cấp), false -> "OFF" (Tắt)
        String status = isEmergency ? "ON" : "OFF";
        device.setAlarmStatus(status);
        deviceRepository.save(device);

        return status;
    }
}
