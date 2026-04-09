package com.example.demo.chucnnang.esp32.chatbot.mess;

import com.example.demo.chucnnang.esp32.chatbot.ChatRequest;
import com.example.demo.chucnnang.esp32.chatbot.ChatResponse;
import com.example.demo.chucnnang.esp32.chatbot.ChatbotService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/messenger")
public class MessengerController {

    @Autowired
    private ChatbotService chatbotService;

    @Value("${facebook.page.access.token}")
    private String PAGE_ACCESS_TOKEN;

    @Value("${facebook.verify.token}")
    private String VERIFY_TOKEN;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * BƯỚC 1: XÁC THỰC WEBHOOK (Facebook gọi cái này khi sếp nhấn "Xác minh và lưu")
     */
    @GetMapping("/webhook")
    public ResponseEntity<String> verifyWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.verify_token") String token,
            @RequestParam("hub.challenge") String challenge) {

        if ("subscribe".equals(mode) && VERIFY_TOKEN.equals(token)) {
            System.out.println("✅ WEBHOOK_VERIFIED");
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    /**
     * BƯỚC 2: NHẬN TIN NHẮN TỪ NGƯỜI DÙNG
     */
    @PostMapping("/webhook")
    public ResponseEntity<Void> handleMessage(@RequestBody String requestBody) {
        try {
            // THÊM DÒNG NÀY ĐỂ CHECK LOG
            System.out.println("\n📬 [MESSENGER] CÓ TIN NHẮN MỚI TỚI RỒI SẾP ƠI!");
            System.out.println("📦 Nội dung JSON: " + requestBody);
            JsonNode root = objectMapper.readTree(requestBody);
            JsonNode messaging = root.path("entry").get(0).path("messaging").get(0);

            if (messaging.has("message") && !messaging.path("message").has("is_echo")) {
                String senderId = messaging.path("sender").path("id").asText();
                String messageText = messaging.path("message").path("text").asText();

                System.out.println("📩 Nhận tin từ Facebook: " + messageText);

                // --- GỌI LOGIC XỬ LÝ CỦA SẾP ---
                // Sếp có thể thay "MAC_ADDRESS_MAC_DINH" bằng MAC thật của ESP32
                ChatRequest chatRequest = ChatRequest.builder()
                        .macAddress("ESP32_SMART_HOME_001")
                        .message(messageText)
                        .build();

                ChatResponse botResponse = chatbotService.processCommand(chatRequest);

                // --- GỬI PHẢN HỒI LẠI MESSENGER ---
                sendReply(senderId, botResponse.getBotResponse());
            }
        } catch (Exception e) {
            System.err.println("❌ Lỗi xử lý tin nhắn Messenger: " + e.getMessage());
        }
        return ResponseEntity.ok().build();
    }

    /**
     * HÀM GỬI TIN NHẮN NGƯỢC LẠI CHO NGƯỜI DÙNG
     */
    private void sendReply(String recipientId, String text) {
        String url = "https://graph.facebook.com/v19.0/me/messages?access_token=" + PAGE_ACCESS_TOKEN;

        Map<String, Object> payload = new HashMap<>();
        Map<String, String> recipient = new HashMap<>();
        recipient.put("id", recipientId);

        Map<String, String> message = new HashMap<>();
        message.put("text", text);

        payload.put("recipient", recipient);
        payload.put("message", message);

        try {
            restTemplate.postForEntity(url, payload, String.class);
            System.out.println("📤 Đã phản hồi: " + text);
        } catch (Exception e) {
            System.err.println("❌ Không thể gửi tin nhắn phản hồi: " + e.getMessage());
        }
    }
}
