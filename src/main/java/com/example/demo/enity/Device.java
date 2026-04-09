package com.example.demo.enity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "devices")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Device {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String macAddress; // Định danh duy nhất để phân biệt các node mạng

    private String deviceName;
    private Boolean isOnline;  // Giám sát trạng thái để xử lý sự cố

    @OneToMany(mappedBy = "device", cascade = CascadeType.ALL)
    private List<Component> components;
    // ---> THÊM CỘT NÀY VÀO <---
    @Column(length = 6)
    private String securityPin; // Mật khẩu mặc định 6 số
    @Column // Bỏ nullable = false
    private Boolean isCustomTextMode = false;

    @Column(length = 255)
    private String customText = "Hoc Vien Ky Thuat Mat Ma"; // Nội dung tối đa 2 dòng LCD (32 ký tự)
    // Trong file Device.java
    @Column(name = "door_status") // Có hoặc không có dòng này đều được nếu đặt tên đúng chuẩn camelCase
    private String doorStatus = "CLOSED";
    // Thêm vào trong class Device
    @Column(name = "alarm_status")
    private String alarmStatus = "OFF"; // Mặc định là OFF để không kêu ầm ĩ lúc mới bật
    // 🔥 THÊM CỘT NÀY: Quản lý quyền sử dụng còi (Master Switch)
    @Builder.Default
    @Column(name = "is_buzzer_enabled")
    private Boolean isBuzzerEnabled = true; // Mặc định là true để còi có thể kêu
    @Column(name = "is_intruder_mail_enabled")
    private Boolean isIntruderMailEnabled = false; // Cờ báo xâm nhập

    @Column(name = "is_asset_mail_enabled")
    private Boolean isAssetMailEnabled = false;    // Cờ báo mất trộm
}
