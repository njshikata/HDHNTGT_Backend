package com.example.demo.chucnnang.esp32.chatbot;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor // Thêm cái này để tránh lỗi ép kiểu/constructor
public class ChatResponse {
    private String botResponse;
    private String actionStatus;
    private String detectedIntent;
}