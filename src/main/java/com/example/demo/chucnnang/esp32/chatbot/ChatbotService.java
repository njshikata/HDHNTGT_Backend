package com.example.demo.chucnnang.esp32.chatbot;

import com.example.demo.chucnnang.esp32.DeviceService;
import com.example.demo.chucnnang.esp32.LCD.DisplayConfigRequest;
import com.example.demo.chucnnang.esp32.chatbot.mess.MessengerService;
import com.example.demo.chucnnang.esp32.door.DoorCommandRequest;
import com.example.demo.chucnnang.esp32.led.AlarmCommandRequest;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class ChatbotService {

    @Autowired private DeviceService deviceService;
    @Autowired private MessengerService messengerService;

    private final String MAC_SECURITY = "F4:65:0B:BF:95:78";
    private final String MAC_HOME = "70:4B:CA:6F:4C:6C";

    private final Map<String, Boolean> awaitingPinMap = new ConcurrentHashMap<>();
    private final Set<String> adminChatIds = Collections.newSetFromMap(new ConcurrentHashMap<>());

    // --- TỪ KHÓA MỞ RỘNG ---
    private final String[] KW_SOS = {"sos", "khẩn cấp", "báo động", "cứu"};
    private final String[] KW_DOOR_OPEN = {"mở cửa", "mở cổng", "bung chốt", "vào nhà", "open door"};
    private final String[] KW_DOOR_CLOSE = {"đóng cửa", "khóa cửa", "chốt cửa", "close door"};
    private final String[] KW_LIGHT_ON = {"bật đèn", "mở đèn", "thắp sáng", "light on"};
    private final String[] KW_LIGHT_OFF = {"tắt đèn", "ngắt đèn", "light off"};
    private final String[] KW_TEMP = {"nhiệt độ", "độ ẩm", "thời tiết", "temp", "humi"};
    private final String[] KW_GAS_FIRE = {"gas", "lửa", "cháy", "khói", "an toàn cháy"};
    private final String[] KW_LCD = {"lcd", "hiện chữ", "viết màn hình", "set màn hình"};
    private final String[] KW_STATUS = {"trạng thái", "kiểm tra", "snapshot", "tình hình"};
    private final String[] KW_PROTECT_ON = {"bật bảo vệ", "kích hoạt an ninh", "canh nhà", "protect on"};
    private final String[] KW_PROTECT_OFF = {"tắt bảo vệ", "hủy an ninh", "an toàn rồi", "protect off"};

    // Mới: Kiểm tra chi tiết từng cảm biến
    private final String[] KW_CHECK_PIR = {"co nguoi khong", "chuyen dong", "ai vao nha", "trom"};
    private final String[] KW_CHECK_IR = {"hang rao", "cong", "vat can", "hong ngoai"};
    private final String[] KW_CHECK_ASSET = {"do dac", "tai san", "mat do", "co ai lay do"};
    private final String[] KW_CHECK_VIB = {"rung lac", "dong dat", "va cham"};
    private final String[] KW_HELP = {"lam duoc gi", "tro giup", "huong dan", "lenh", "help"};

    public void registerAdmin(String chatId) {
        adminChatIds.add(chatId);
    }

    public ChatResponse processCommand(ChatRequest request) {
        String rawMsg = request.getMessage();
        String msg = removeAccents(rawMsg.toLowerCase().trim());
        String mac = request.getMacAddress();

        try {
            if (awaitingPinMap.getOrDefault(mac, false)) return handlePinWorkflow(mac, rawMsg);

            // 1. HƯỚNG DẪN & TRỢ GIÚP
            if (isMatch(msg, KW_HELP)) {
                return buildResponse("🤖 **DANH SÁCH LỆNH CỦA SAGARI AI:**\n" +
                        "🛡️ 'Bật bảo vệ': Chế độ gửi tin báo động chủ động.\n" +
                        "🔑 'Mở cửa': Yêu cầu nhập PIN.\n" +
                        "🌡️ 'Nhiệt độ': Xem chỉ số môi trường.\n" +
                        "💡 'Bật đèn': Điều khiển thiết bị.\n" +
                        "🚨 'SOS': Kích hoạt báo động khẩn cấp.\n" +
                        "🔍 'Có người không?': Check PIR sensor.\n" +
                        "📝 'LCD thành [Nội dung]': Cập nhật màn hình.", "SUCCESS", "HELP");
            }

            // 2. CHẾ ĐỘ BẢO VỆ
            if (isMatch(msg, KW_PROTECT_ON)) {
                return buildResponse("🛡️ **SAGARI ĐANG TRỰC CHIẾN!** Tớ sẽ theo dõi 24/7. Có hỏa hoạn, rò rỉ gas hay mất trộm tớ sẽ nhắn tin báo sếp ngay!", "SUCCESS", "SECURITY_ACTIVE");
            }
            if (isMatch(msg, KW_PROTECT_OFF)) {
                return buildResponse("🟢 Đã tắt chế độ bảo vệ. Chúc sếp một ngày bình yên!", "SUCCESS", "SECURITY_DEACTIVE");
            }

            // 3. KIỂM TRA CHI TIẾT AN NINH (QUERY SENSORS)
            DeviceSnapshot secSnap = deviceService.getDeviceSnapshot(MAC_SECURITY);
            if (isMatch(msg, KW_CHECK_PIR)) {
                String pir = secSnap.getComponentValue("CHUYEN_DONG_PIR");
                return buildResponse(pir.equals("YES") ? "👤 **CẢNH BÁO:** Phát hiện có chuyển động trong khu vực!" : "✅ Khu vực an ninh hiện tại không có người sếp nhé.", "SUCCESS", "CHECK_PIR");
            }
            if (isMatch(msg, KW_CHECK_ASSET)) {
                String asset = secSnap.getComponentValue("BAO_VE_TAI_SAN");
                return buildResponse(asset.equals("STOLEN!!!") ? "🚨 **MẤT TRỘM!** Đồ vật đã bị di dời khỏi vị trí bảo vệ!" : "💎 Tài sản vẫn đang được bảo vệ an toàn sếp ơi.", "SUCCESS", "CHECK_ASSET");
            }
            if (isMatch(msg, KW_CHECK_IR)) {
                String ir = secSnap.getComponentValue("HANG_RAO_IR");
                return buildResponse(ir.equals("YES") ? "🚧 **HÀNG RÀO BỊ CHẶN:** Có vật cản tại lối vào!" : "✅ Hàng rào hồng ngoại thông thoáng.", "SUCCESS", "CHECK_IR");
            }

            // 4. SOS & ĐIỀU KHIỂN CỬA/ĐÈN/LCD/STATUS (Giữ nguyên logic sếp đã ổn định)
            if (isMatch(msg, KW_SOS)) {
                deviceService.setEmergencyMode(MAC_SECURITY, true);
                broadcastToAdmins("🚨 **CẢNH BÁO SOS:** Sếp kích hoạt báo động khẩn cấp!");
                return buildResponse("🚨 **LỆNH SOS ĐÃ KÍCH HOẠT!** Tớ đã bật còi báo động toàn hệ thống!", "SUCCESS", "EMERGENCY");
            }
            if (isMatch(msg, KW_DOOR_OPEN)) {
                awaitingPinMap.put(mac, true);
                return buildResponse("🔑 Lệnh mở cửa đã nhận. **Sếp vui lòng nhập mã PIN** để xác nhận nhé!", "REQUIRE_PIN", "DOOR_AUTH");
            }
            if (isMatch(msg, KW_DOOR_CLOSE)) {
                deviceService.executeDoorCommand(new DoorCommandRequest(MAC_SECURITY, "CMD_DOOR_CLOSE", null));
                return buildResponse("🔒 Rõ! Cửa đã được **KHÓA** chặt.", "SUCCESS", "DOOR_CLOSE");
            }
            if (isMatch(msg, KW_LIGHT_ON)) {
                deviceService.executeAlarmCommand(new AlarmCommandRequest(MAC_HOME, "ON"));
                return buildResponse("💡 Đã bật đèn tại ESP2. Nhà mình sáng rồi sếp ạ!", "SUCCESS", "LIGHT_ON");
            }
            if (isMatch(msg, KW_LIGHT_OFF)) {
                deviceService.executeAlarmCommand(new AlarmCommandRequest(MAC_HOME, "OFF"));
                return buildResponse("🟢 Đã tắt đèn. Tiết kiệm điện cho sếp!", "SUCCESS", "LIGHT_OFF");
            }

            // 5. TRUY VẤN MÔI TRƯỜNG & CHÁY NỔ (ESP2)
            if (isMatch(msg, KW_TEMP)) {
                DeviceSnapshot snap = deviceService.getDeviceSnapshot(MAC_HOME);
                return buildResponse(String.format("🌡️ Nhiệt độ: **%s°C**, Độ ẩm: **%s%%**.",
                        snap.getComponentValue("NHIET_DO"), snap.getComponentValue("DO_AM")), "SUCCESS", "ENV_QUERY");
            }
            if (isMatch(msg, KW_GAS_FIRE)) {
                DeviceSnapshot snap = deviceService.getDeviceSnapshot(MAC_HOME);
                boolean danger = snap.getAlarmStatus().equals("ON");
                return buildResponse(danger ? "⚠️ **CẢNH BÁO:** Đang có rò rỉ Gas hoặc Lửa!" : "✅ An toàn cháy nổ tuyệt đối.", "SUCCESS", "SAFETY_QUERY");
            }

            // 6. CHÀO HỎI & STATUS
            if (isMatch(msg, KW_STATUS)) {
                String rep = "📊 **SNAPSHOT HỆ THỐNG**\n" +
                        "🏠 Cổng: " + (secSnap.getIsOnline() ? "Online" : "Offline") + " | Cửa: " + secSnap.getDoorStatus() + "\n" +
                        "⏰ Cập nhật: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                return buildResponse(rep, "SUCCESS", "STATUS");
            }
            if (msg.contains("chao") || msg.contains("hello") || msg.contains("hi")) {
                return buildResponse("Chào sếp! Sagari AI đã sẵn sàng phục vụ. Sếp cần kiểm tra an ninh hay mở cửa ạ?", "SUCCESS", "GREETING");
            }

        } catch (Exception e) {
            return buildResponse("❌ Lỗi: " + e.getMessage(), "ERROR", "SYSTEM_ERROR");
        }
        return buildResponse("🤔 Sagari chưa học lệnh này. Sếp thử nhắn 'Help' để xem em làm được gì nhé!", "FAILED", "UNKNOWN");
    }

    // --- CÁC HÀM PHỤ TRỢ (PROACTIVE ALERT, BROADCAST, PIN WORKFLOW...) GIỮ NGUYÊN ---
    public void sendProactiveAlert(String content) {
        broadcastToAdmins("🚨 [CẢNH BÁO TỰ ĐỘNG]\n" + content);
    }

    private void broadcastToAdmins(String message) {
        for (String chatId : adminChatIds) messengerService.sendReply(chatId, message);
    }

    private ChatResponse handlePinWorkflow(String mac, String pin) {
        if (pin.equalsIgnoreCase("hủy")) { awaitingPinMap.put(mac, false); return buildResponse("Đã hủy lệnh.", "SUCCESS", "CANCEL"); }
        try {
            deviceService.executeDoorCommand(new DoorCommandRequest(MAC_SECURITY, "CMD_DOOR_OPEN", pin));
            awaitingPinMap.put(mac, false);
            return buildResponse("🔓 **XÁC NHẬN CHUẨN!** Cửa đã mở. Mời sếp vào nhà ạ!", "SUCCESS", "DOOR_OPEN_OK");
        } catch (RuntimeException e) {
            return buildResponse("❌ " + e.getMessage() + " (Nhắn 'hủy' để thoát)", "REQUIRE_PIN", "PIN_FAIL");
        }
    }

    private boolean isMatch(String msg, String[] keywords) {
        return Arrays.stream(keywords).anyMatch(kw -> msg.contains(removeAccents(kw.toLowerCase())));
    }
    private ChatResponse buildResponse(String botRes, String status, String intent) {
        return ChatResponse.builder().botResponse(botRes).actionStatus(status).detectedIntent(intent).build();
    }
    private String removeAccents(String str) {
        if (str == null) return null;
        String nfdNormalizedString = Normalizer.normalize(str, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(nfdNormalizedString).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
    }
}