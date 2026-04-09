package com.example.demo.chucnnang.esp32.chatbot;

import com.example.demo.chucnnang.esp32.DeviceService;
import com.example.demo.chucnnang.esp32.LCD.DisplayConfigRequest;
import com.example.demo.chucnnang.esp32.door.DoorCommandRequest;
import com.example.demo.chucnnang.esp32.led.AlarmCommandRequest;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceLogResponse;
import com.example.demo.chucnnang.esp32.thietbi.dto.DeviceSnapshot;
import com.example.demo.chucnnang.esp32.SwictHT.AssetSecurityRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ChatbotService {

    @Autowired
    private DeviceService deviceService;

    private final Random random = new Random();

    // --- BỘ TỪ KHÓA ĐA TẦNG (Bao phủ >200 biến thể, lóng, viết tắt) ---
    private final String[] KW_EMERGENCY_PRIORITY = {"báo động ngay", "cảnh báo khẩn", "sos", "cấp cứu", "báo động liên tục"};
    private final String[] KW_GREETING = {
            "chào", "hi", "hello", "alo", "bot", "ông giáo", "bạn hiền", "dậy đi", "tớ về",
            "hey", "cưng ơi", "vừa về", "chào cậu", "cậu ơi", "helo", "helo bạn", "chào bạn nhé",
            "bot ơi", "ê bot", "nghe nè", "có đó không", "xin chào", "hi sếp", "tớ đây",
            "bạn ơi", "bạn à", "bot à", "admin ơi", "ad ơi", "đang trực không", "nghe tớ bảo"
    };
    private final String[] KW_DOOR_OPEN = {"mở cửa", "mở cổng", "bung chốt", "vào nhà", "unlock", "tháo chốt", "mở khóa", "vào thôi", "open"};
    private final String[] KW_DOOR_CLOSE = {"đóng cửa", "khóa cửa", "đi ngủ", "chốt cửa", "lock", "đóng cổng", "an toàn đi", "close", "cài then"};
    private final String[] KW_TEMP_HUMI = {"nhiệt độ", "nóng", "lạnh", "độ ẩm", "thời tiết", "bao nhiêu độ", "môi trường", "temp", "nhiệt phòng", "mát không", "nóng ko", "ẩm ko"};
    private final String[] KW_ALARM_ON = {"bật đèn", "báo động", "sos", "cứu", "có trộm", "đột nhập", "cướp", "hú còi", "kích hoạt", "bật còi", "cảnh báo", "phòng thủ"};
    private final String[] KW_ALARM_OFF = {"tắt đèn", "tắt báo động", "yên tĩnh", "an toàn rồi", "nhầm thôi", "ngừng hú", "dừng báo động", "tắt còi", "hết trộm"};
    private final String[] KW_ASSET = {"tài sản", "mất trộm", "đồ đạc", "đồ của tớ", "còn không", "còn ko", "xe", "két sắt", "đồ còn", "check đồ", "mất không", "còn đó không", "vật dụng"};
    private final String[] KW_LCD = {"hiện chữ", "nhắn", "ghi", "bảo", "thông báo", "set màn hình", "hiển thị", "lcd", "viết lên", "đổi chữ", "cài lcd", "chữ"};
    // Từ khóa để HỎI nội dung đang hiển thị
    // Từ khóa để HỎI nội dung đang hiển thị
    // 1. Cập nhật lại bộ QUERY: Thêm các biến thể có chữ "lcd" ở giữa
    private final String[] KW_LCD_QUERY = {
            "lcd hiện gì", "lcd hiện chữ gì", "nội dung lcd",
            "lcd đang là gì", "xem lcd", "text trên lcd", "văn bản trên lcd",
            "lcd đang hiện j", "lcd đang hiển thị", "lcd hiển thị gì",
            "hiện tại lcd đang hiển thị gì", "lcd đang chạy gì"
    };

    // 2. Cập nhật lại bộ SET: Bỏ "hiển thị" và "chữ" vì nó quá chung chung
    private final String[] KW_LCD_SET = {
            "setup lcd thành", "setup lcd", "để văn bản lcd thành",
            "văn bản lcd thành", "nội dung lcd thành", "lcd thành",
            "set lcd thành", "đổi lcd thành", "viết lên lcd"
    };
    private final String[] KW_STATUS = {"trạng thái", "kiểm tra", "tổng quát", "mọi thứ", "hết xem", "tình hình", "báo cáo", "online", "snapshot", "quét xung quanh", "tất cả"};
    private final String[] KW_DOOR_QUERY = {
            "đóng chưa", "mở chưa", "trạng thái cửa", "đang đóng hay mở",
            "cửa sao rồi", "check cửa", "cửa đóng hay mở", "cửa thế nào"
    };
    // Thêm/Cập nhật vào phần khai báo biến
    private final String[] KW_LIGHT_ON = {"bật đèn", "mở đèn", "thắp sáng", "lên đèn", "bật điện", "báo động", "sos", "có trộm", "hú còi", "kích hoạt"};
    private final String[] KW_LIGHT_OFF = {"tắt đèn", "ngắt đèn", "tắt điện", "tắt báo động", "yên tĩnh", "dừng báo động", "tắt còi", "hết trộm"};
    private final String[] KW_LIGHT_QUERY = {
            "đèn đang", "đèn bật hay tắt", "đèn sáng không", "check đèn",
            "trạng thái đèn", "đèn sao rồi", "đèn tắt chưa", "đèn sáng chưa"
    };
    private ChatResponse queryDoorStatus(String mac) {
        // Lấy cấu hình hiện tại từ Service (ESP32 đang đồng bộ theo cái này)
        Map<String, Object> config = deviceService.getDisplayConfig(mac);
        String status = (String) config.getOrDefault("doorStatus", "CMD_DOOR_CLOSE");

        // Kiểm tra xem là lệnh đóng hay mở
        boolean isClosed = status.contains("CLOSE");

        if (isClosed) {
            return buildResponse(Arrays.asList(
                    "🚪 Tớ vừa check xong, cửa nhà mình đang **ĐÓNG** chặt chẽ nhé cậu. Cứ yên tâm!",
                    "Báo cáo với cậu là cửa đang **ĐÓNG**. Hệ thống bot vẫn đang kiểm soát tốt.",
                    "Yên tâm nhé bạn hiền, cửa hiện tại đang **ĐÓNG**. Mọi thứ vẫn rất an toàn."
            ), "SUCCESS", "QUERY_DOOR");
        } else {
            return buildResponse(Arrays.asList(
                    "⚠️ Cậu ơi, cửa hiện tại đang **MỞ** nhé. Cậu có quên đóng không đấy?",
                    "Tớ thấy cửa đang ở trạng thái **MỞ**. Nếu cậu không ở gần đó thì nên kiểm tra lại nha.",
                    "Cửa đang **MỞ** cậu ạ. Tớ vẫn đang túc trực, nhưng cậu nhớ chú ý an toàn nhé!"
            ), "SUCCESS", "QUERY_DOOR");
        }
    }
    private ChatResponse queryLightStatus(String mac) {
        // Giả sử config lưu trạng thái alarmStatus là "ON" hoặc "OFF"
        Map<String, Object> config = deviceService.getDisplayConfig(mac);
        String status = (String) config.getOrDefault("alarmStatus", "OFF");

        boolean isOn = "ON".equalsIgnoreCase(status);

        if (isOn) {
            return buildResponse(Arrays.asList(
                    "💡 Đèn hiện tại đang **SÁNG** sếp nhé. Tớ vẫn đang để chế độ cảnh báo đấy!",
                    "Báo cáo: Hệ thống đèn đang **BẬT**. Mọi thứ trông rất rực rỡ sếp ạ.",
                    "Đèn đang ở trạng thái **ON**. Sếp có muốn tớ tắt đi cho tiết kiệm điện không?"
            ), "SUCCESS", "QUERY_LIGHT");
        } else {
            return buildResponse(Arrays.asList(
                    "🌚 Đèn đang **TẮT** sếp ạ. Không gian đang rất yên tĩnh.",
                    "Tớ vừa check xong, đèn đang **TẮT**. Hệ thống Vanguard vẫn đang canh phòng trong bóng tối.",
                    "Hiện tại đèn không bật (OFF) sếp nhé."
            ), "SUCCESS", "QUERY_LIGHT");
        }
    }
    public ChatResponse processCommand(ChatRequest request) {
        String msg = request.getMessage().toLowerCase().trim();
        String mac = request.getMacAddress();
        AuthSession session = deviceSessions.computeIfAbsent(mac, k -> new AuthSession());

        try {
            // --- 0. TRẠNG THÁI HỘI THOẠI & KHÓA (ƯU TIÊN CAO NHẤT) ---
            if (session.isLocked()) {
                long remainingMins = (session.lockoutUntil - System.currentTimeMillis()) / 60000 + 1;
                return buildResponse("⚠️ Hệ thống đang khóa, thử lại sau " + remainingMins + " phút sếp nhé.", "LOCKED", "LOCKOUT");
            }
            if (awaitingPinMap.getOrDefault(mac, false)) {
                return handlePinEntry(mac, msg); // Hàm xử lý PIN riêng cho gọn
            }

            // --- 1. LỆNH KHẨN CẤP (CHỈ KHI YÊU CẦU ĐÍCH DANH) ---
            if (isMatch(msg, KW_EMERGENCY_PRIORITY)) {
                deviceService.executeAlarmCommand(new AlarmCommandRequest(mac, "ON"));
                return buildResponse("🚨 **LỆNH KHẨN CẤP:** Đã kích hoạt báo động toàn hệ thống!", "SUCCESS", "EMERGENCY_ACTIVE");
            }
            if (isMatch(msg, KW_LCD_QUERY)) {
                return queryLcdStatus(mac);
            }
            // --- 2. LỆNH THỰC THI (ACTION - LÀM NGAY) ---
            // Đưa LCD SET lên đây để không bị các lệnh query "đè"
            if (isMatch(msg, KW_LCD_SET)) {
                if (msg.contains("?") || msg.contains("gì") || msg.contains(" j ") || msg.endsWith(" j")) {
                    return queryLcdStatus(mac);
                }
                String content = extractContent(request.getMessage());

                if (!content.isEmpty()) {
                    // Gửi lệnh xuống hệ thống ESP32
                    deviceService.updateDisplayConfig(new DisplayConfigRequest(mac, true, content));

                    // Trả về các câu phản hồi đa dạng, dễ hiểu và thân thiện
                    return buildResponse(Arrays.asList(
                            "Đã rõ! Tớ đã lược bỏ dấu để ESP32 hiển thị chuẩn và hiện chữ: **\"" + content + "\"** lên màn hình rồi sếp nhé.",
                            "Rõ sếp! Nội dung **\"" + content + "\"** đã được tớ 'lên sóng' trên LCD. Trông rất chuyên nghiệp ạ!",
                            "Xong rồi ạ! Tớ đã cập nhật chữ **\"" + content + "\"** lên màn hình. Chúc sếp một ngày làm việc năng suất để sớm đạt 70kg nhé!",
                            "Đã thực hiện lệnh! LCD hiện đang hiển thị: **\"" + content + "\"**. Sếp cần tớ viết thêm gì nữa không?",
                            "Rõ! Tớ đã gửi bản tin: **\"" + content + "\"** xuống thiết bị. Mọi thứ vận hành hoàn hảo sếp ạ!"
                    ), "SUCCESS", "UPDATE_LCD");
                } else {
                    // Trường hợp sếp ra lệnh chung chung mà không có nội dung chữ
                    return buildResponse(Arrays.asList(
                            "Sếp ơi, sếp muốn tớ hiện chữ gì lên LCD thế? Nhắn cho tớ nội dung nhé!",
                            "Tớ đã sẵn sàng ghi chữ, nhưng sếp chưa bảo tớ ghi gì cả. Sếp nhắn 'LCD thành [Nội dung]' nha.",
                            "Lệnh đã nhận, nhưng nội dung đang trống. Sếp muốn tớ hiện chữ gì lên màn hình ạ?"
                    ), "FAILED", "UPDATE_LCD_EMPTY");
                }
            }

            if (isMatch(msg, KW_DOOR_OPEN)) {
                awaitingPinMap.put(mac, true);
                return buildResponse("🔑 Cho tớ xin mã PIN để mở cửa sếp nhé!", "REQUIRE_PIN", "AWAITING_PIN");
            }

            if (isMatch(msg, KW_DOOR_CLOSE)) {
                deviceService.executeDoorCommand(new DoorCommandRequest(mac, "CMD_DOOR_CLOSE", null));
                return buildResponse("Rõ! Cửa đã đóng và cài then điện tử.", "SUCCESS", "CLOSE_DOOR");
            }

            if (isMatch(msg, KW_LIGHT_ON)) {
                deviceService.executeAlarmCommand(new AlarmCommandRequest(mac, "ON"));
                return buildResponse("💡 Đã bật đèn/còi báo động sếp nhé!", "SUCCESS", "ALARM_ON");
            }

            if (isMatch(msg, KW_LIGHT_OFF)) {
                deviceService.executeAlarmCommand(new AlarmCommandRequest(mac, "OFF"));
                return buildResponse("🟢 Đã tắt báo động. Không gian đã yên tĩnh.", "SUCCESS", "ALARM_OFF");
            }

            // --- 3. LỆNH TRUY VẤN (QUERY - HỎI MỚI NÓI) ---
            if (isMatch(msg, KW_DOOR_QUERY)) return queryDoorStatus(mac);
            if (isMatch(msg, KW_LIGHT_QUERY)) return queryLightStatus(mac);
            if (isMatch(msg, KW_TEMP_HUMI)) return queryEnvironmental(mac);
            if (isMatch(msg, KW_STATUS)) return buildSnapshotResponse(mac);

            // Kiểm tra tài sản (Đưa xuống nhóm Query)
            if (isMatch(msg, KW_ASSET)) {
                AssetSecurityRequest asset = deviceService.getDedicatedAssetStatus(mac);
                if ("STOLEN!!!".equals(asset.getAssetStatus())) {
                    return buildResponse("⚠️ **CẢNH BÁO:** Tớ vừa check thì đồ đạc đã bị di dời! Sếp kiểm tra ngay!", "ALARM_ACTIVE", "ASSET_STOLEN");
                }
                return buildResponse("🛡️ Đồ đạc vẫn an toàn, sếp cứ yên tâm.", "SUCCESS", "ASSET_SECURED");
            }

            // --- 4. CHÀO HỎI ---
            if (isMatch(msg, KW_GREETING)) {
                return buildResponse(Arrays.asList(
                        "Chào sếp! bot nghe đây, sếp cần điều khiển gì ạ?",
                        "Chào bạn hiền! Vanguard vẫn đang trực chiến 24/7."
                ), "SUCCESS", "GREETING");
            }

        } catch (Exception e) {
            System.err.println("bot Error Log: " + e.getMessage());
            return buildResponse("Ối sếp ơi, tớ gặp lỗi kết nối ESP32 rồi.", "ERROR", "UNKNOWN");
        }

        return buildResponse("Câu này tớ chưa hiểu, sếp bảo 'mở cửa' hoặc 'set LCD' xem sao.", "FAILED", "UNKNOWN");
    }

    // --- CÁC HÀM TRỢ GIÚP (VIP HELPERS) ---

    private boolean isMatch(String msg, String[] keywords) {
        // Sử dụng Regex để đảm bảo bắt đúng từ đứng độc lập, không bắt chữ cái nằm trong từ khác
        return Arrays.stream(keywords).anyMatch(kw ->
                Pattern.compile("\\b" + Pattern.quote(kw) + "\\b", Pattern.CASE_INSENSITIVE)
                        .matcher(msg).find()
        );
    }

    private ChatResponse buildResponse(Object pool, String status, String intent) {
        String res = (pool instanceof List) ? ((List<String>) pool).get(random.nextInt(((List<String>) pool).size())) : (String) pool;
        return ChatResponse.builder().botResponse(res).actionStatus(status).detectedIntent(intent).build();
    }

    // --- Hàm bóc tách nội dung văn bản ---
    private String extractContent(String raw) {
        // Regex này sẽ quét sạch các cụm từ mồi như "bạn ơi setup lcd thành..."
        String clean = raw.replaceAll("(?i)(bạn ơi|bạn à|bot ơi|quản gia ơi|hãy|giúp tớ|setup|để văn bản|văn bản|nội dung|thành|lcd|set|cài đặt|hiển thị|hiện chữ|nhắn|ghi|bảo|viết lên|chữ)", "").trim();

        // Loại bỏ các ký tự dấu câu thừa ở đầu câu sau khi xóa từ khóa (như dấu : hoặc khoảng trắng)
        clean = clean.replaceAll("^[:\\s-]+", "").trim();

        // Cuối cùng là ép về không dấu
        return removeAccents(clean);
    }

    private ChatResponse queryEnvironmental(String mac) {
        List<DeviceLogResponse> logs = deviceService.getLatestStatus(mac);
        String tempVal = "N/A";
        String humiVal = "N/A";
        for (DeviceLogResponse log : logs) {
            if (log.getComponentName().toLowerCase().contains("nhiệt")) tempVal = log.getLatestValue();
            if (log.getComponentName().toLowerCase().contains("ẩm")) humiVal = log.getLatestValue();
        }

        String advice = "";
        try {
            double t = Double.parseDouble(tempVal.replaceAll("[^0-9.]", ""));
            if (t > 32) advice = "\n💡 **Tip:** Trời hơi nóng sếp ơi, uống nhiều nước để giữ sức khỏe cho mục tiêu 70kg nhé!";
        } catch (Exception ignored) {}

        return buildResponse("Báo cáo sếp: Nhiệt độ " + tempVal + "°C, độ ẩm " + humiVal + "%." + advice, "SUCCESS", "QUERY_SENSOR");
    }

    private ChatResponse buildSnapshotResponse(String mac) {
        DeviceSnapshot snap = deviceService.getDeviceSnapshot(mac);
        String details = snap.getComponents().stream()
                .map(c -> "➤ " + c.getComponentName() + ": **" + c.getLatestValue() + "**")
                .collect(Collectors.joining("\n"));

        return buildResponse("📊 **BÁO CÁO NHANH HỆ THỐNG**\n" +
                "Thiết bị: " + snap.getDeviceName() + " [" + (snap.getIsOnline() ? "🟢 Online" : "🔴 Offline") + "]\n" +
                details + "\nHệ thống vận hành hoàn hảo!", "SUCCESS", "GET_STATUS");
    }
    private ChatResponse queryLcdStatus(String mac) {
        // Gọi xuống DeviceService để lấy config thực tế của thiết bị
        Map<String, Object> config = deviceService.getDisplayConfig(mac);
        String currentText = (String) config.getOrDefault("text", "Vanguard Active");
        Boolean isCustomMode = (Boolean) config.getOrDefault("isCustomMode", false);

        // Nếu đang bị khóa (isDeviceLocked), config.get("text") sẽ trả về "SYSTEM LOCKED!"
        if ("SYSTEM LOCKED!".equals(currentText)) {
            return buildResponse("⚠️ Hiện tại hệ thống đang bị **KHÓA CỨNG**, màn hình LCD chỉ hiển thị thông báo bảo mật: **'SYSTEM LOCKED!'**", "LOCKED", "QUERY_LCD");
        }

        if (Boolean.TRUE.equals(isCustomMode)) {
            return buildResponse(Arrays.asList(
                    "Báo cáo sếp, trên LCD đang hiện dòng chữ: **\"" + currentText + "\"** ạ.",
                    "Tớ check rồi, văn bản đang hiển thị là: **\"" + currentText + "\"** sếp nhé.",
                    "Dạ, LCD hiện đang hiện nội dung: **\"" + currentText + "\"**. Sếp có muốn đổi chữ khác không?"
            ), "SUCCESS", "QUERY_LCD");
        } else {
            return buildResponse("Hiện tại màn hình đang ở **chế độ mặc định** (hiện thông số hệ thống). Tuy nhiên, nếu sếp bật chế độ tùy chỉnh, nội dung sẽ là: **\"" + currentText + "\"**.", "SUCCESS", "QUERY_LCD");
        }
    }
    // Thêm class này vào trong ChatbotService
    private static class AuthSession {
        int failCount = 0;
        long lockoutUntil = 0;
        boolean awaitingPin = false;

        boolean isLocked() {
            return System.currentTimeMillis() < lockoutUntil;
        }
    }

    // Lưu trữ session cho từng thiết bị
    private final Map<String, AuthSession> deviceSessions = new ConcurrentHashMap<>();
    // Map để ghi nhớ trạng thái hội thoại: MAC -> Đang chờ PIN (true/false)
    private final Map<String, Boolean> awaitingPinMap = new HashMap<>();
    // --- Hàm xóa dấu tiếng Việt ---
    private String removeAccents(String str) {
        if (str == null) return null;
        String nfdNormalizedString = Normalizer.normalize(str, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        String result = pattern.matcher(nfdNormalizedString).replaceAll("");
        return result.replace('đ', 'd').replace('Đ', 'D').trim();
    }
    private ChatResponse handlePinEntry(String mac, String msg) {
        // 1. Cho phép sếp hủy lệnh nếu đổi ý
        if (msg.contains("hủy") || msg.contains("thôi") || msg.contains("không mở nữa")) {
            awaitingPinMap.put(mac, false);
            return buildResponse("Đã hủy lệnh mở cửa theo ý sếp. Tớ quay lại trạng thái canh gác!", "SUCCESS", "CANCEL_OPEN");
        }

        // 2. Thử thực thi lệnh mở cửa với mã PIN chính là nội dung tin nhắn sếp vừa gửi
        try {
            // Gọi xuống DeviceService để check PIN (Logic đếm số lần sai và khóa 5p nằm ở đây)
            deviceService.executeDoorCommand(new DoorCommandRequest(mac, "CMD_DOOR_OPEN", msg));

            // Nếu code chạy đến đây mà không throw lỗi => PIN đúng
            awaitingPinMap.put(mac, false); // Thoát trạng thái chờ PIN
            return buildResponse("🔓 **XÁC NHẬN CHUẨN!** Cửa đã được mở. Mời sếp vào nhà nghỉ ngơi ạ.", "SUCCESS", "OPEN_DOOR_SUCCESS");

        } catch (RuntimeException e) {
            // Nếu DeviceService ném ra lỗi (Sai PIN hoặc Đang bị khóa)
            String errorMsg = e.getMessage();

            if (errorMsg.contains("KHÓA") || errorMsg.contains("SAI 3 LẦN")) {
                awaitingPinMap.put(mac, false); // Thoát trạng thái chờ vì hệ thống đã khóa cứng
                return buildResponse("⚠️ " + errorMsg, "LOCKED", "SECURITY_ALARM");
            }

            // Nếu chỉ là sai PIN thông thường và còn lượt thử
            return buildResponse("❌ " + errorMsg + " Sếp nhập lại mã PIN hoặc nhắn 'hủy' để thoát nhé.", "REQUIRE_PIN", "PIN_WRONG");
        }
    }
}