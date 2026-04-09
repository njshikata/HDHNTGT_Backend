package com.example.demo.enity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "device_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "component_id")
    private Component component;

    private String dataValue; // Lưu mọi giá trị: "28.5", "OPEN", "CLOSE"
    private String statusMsg; // Khớp với log.message: "RFID_SUCCESS", "INTRUDER_DETECTED"

    private Boolean isAlarm;  // Đánh dấu nếu là sự kiện từ Ngắt (Interrupt) [cite: 42]

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now(); // Lịch sử thời gian thực
}
