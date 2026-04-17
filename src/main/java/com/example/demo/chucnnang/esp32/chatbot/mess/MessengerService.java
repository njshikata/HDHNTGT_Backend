package com.example.demo.chucnnang.esp32.chatbot.mess;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

@Service
public class MessengerService {
    @Value("${facebook.page.access.token}")
    private String PAGE_ACCESS_TOKEN;

    private final RestTemplate restTemplate = new RestTemplate();

    public void sendReply(String recipientId, String text) {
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
        } catch (Exception e) {
            System.err.println("❌ Lỗi gửi Messenger: " + e.getMessage());
        }
    }
}