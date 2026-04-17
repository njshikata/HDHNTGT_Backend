package com.example.demo.chucnnang.esp32.gmail;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EmailService {
    @Autowired private JavaMailSender mailSender;

    // 💡 HÀM DUY NHẤT ĐỂ GỬI CẢNH BÁO
    public void sendListEmail(List<String> recipients, String subject, String body) {
        if (recipients == null || recipients.isEmpty()) {
            System.out.println("VIP LOG: Không có User nào đăng ký nhận thông báo này. Hủy gửi mail.");
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("qkhai818@gmail.com");
        message.setTo(recipients.toArray(new String[0])); // Gửi cho tất cả email trong danh sách
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);
            System.out.println("VIP LOG: Đã gửi mail tới " + recipients.size() + " người dùng được cấp phép.");
        } catch (Exception e) {
            System.err.println("Lỗi gửi mail: " + e.getMessage());
        }
    }
}