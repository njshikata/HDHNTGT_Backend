package com.example.demo.chucnnang.esp32.chatbot;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chatbot")
public class ChatBotController {

    @Autowired
    private ChatbotService chatbotService;

    @PostMapping("/command")
    public ResponseEntity<ChatResponse> chatCommand(@RequestBody ChatRequest request) {
        return ResponseEntity.ok(chatbotService.processCommand(request));
    }
}