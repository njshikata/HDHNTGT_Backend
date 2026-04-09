package com.example.demo.chucnnang.esp32.gmail;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class EmailService {
    @Autowired
    private JavaMailSender mailSender;

    public void sendSecurityAlert(String macAddress) {
        SimpleMailMessage message = new SimpleMailMessage();

        // QUAN TRỌNG: Phải có dòng setFrom này và trùng với spring.mail.username
        message.setFrom("qkhai818@gmail.com");

        message.setTo("quangkh2004@gmail.com");
        message.setSubject("⚠️ CẢNH BÁO BẢO MẬT - SMART HOME");
        message.setText("Thiết bị (MAC: " + macAddress + ") đã nhập sai mật khẩu cửa quá 3 lần.\n"
                + "Hệ thống đã tạm thời khóa lệnh mở cửa từ xa trong 5 phút.");

        mailSender.send(message);
        System.out.println("Email alert sent successfully!");
    }
    public void sendDetailedSecurityAlert(String macAddress, String subject, String alertType, String detailedStatus) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("qkhai818@gmail.com");
        message.setTo("quangkh2004@gmail.com");
        message.setSubject(subject + " [" + macAddress + "]");

        String body = "🔔 HỆ THỐNG CẢNH BÁO THÔNG MINH\n"
                + "==================================\n"
                + "Lý do: " + alertType + "\n"
                + "Thời gian: " + LocalDateTime.now() + "\n"
                + "----------------------------------\n"
                + detailedStatus
                + "==================================\n"
                + "Lưu ý: Hệ thống sẽ gửi báo cáo tiếp theo sau 2 phút nếu sự cố vẫn tiếp diễn.";

        message.setText(body);
        mailSender.send(message);
        System.out.println("Detailed email sent for: " + alertType);
    }
}
