package com.example.demo.securyty.endpoint;

public class Endpoints {

    // ======================
    // 🌐 PUBLIC (ESP32 có thể truy cập để Auth)
    // ======================
    // ======================
    public static final String[] PUBLIC_GET = {
            "/api/auth/exists/**",
            "/api/public/device-status/**",
            "/api/devices/*/password",
            "/api/devices/*/display",
            "/api/devices/snapshot/**",
            "/api/devices/latest/**",
            "/api/devices/*/extra",
            "/api/devices/latest-any",
            "/api/devices/all",
            "/api/devices/asset-security/status/**",
            "/api/messenger/webhook",
            "/api/home/*/display"
    };

    public static final String[] PUBLIC_PUT = {
            "/api/devices/password",
            "/api/devices/display",
            "/api/devices/door/command",
            "/api/devices/alarm/command",
            "/alarm-toggle",
            "/api/devices/buzzer-system",
            "/api/home/**",
            "/api/devices/mail-settings/**",
            "/api/devices/emergency" // 👈 THÊM DÒNG NÀY VÀO ĐÂY
    };

    public static final String[] PUBLIC_POST = {
            "/api/auth/register",
            "/api/auth/login",
            "/api/devices/sync",
            "/api/devices/asset-sync",
            "/api/chatbot/command",
            "/api/messenger/webhook",
            "/api/devices/register",
            "/api/devices/sync-all",
            "/api/home/sync",
            "/api/security/intruder-alert/**",
            "/api/security/asset-alert/**",
            // Sửa /api/security/ thành /api/devices/
            "/api/devices/intruder-alert/**",
            "/api/devices/asset-alert/**",
    };
    // PUT: Chỉ User/Admin sau khi đăng nhập mới được gọi

    // ======================
    // 👤 USER + ADMIN (Xem log, xem thiết bị)
    // ======================
    public static final String[] USER_ADMIN_GET = {
            "/api/user/**",
            "/api/logs/my-device/**", // Xem nhật ký của riêng mình
            "/api/devices/my-list/**"
    };

    public static final String[] USER_ADMIN_POST = {
            "/api/devices/control/**" // Gửi lệnh điều khiển Servo/LED
    };

    // ======================
    // 🔐 ADMIN ONLY (Quản lý kho, quản lý người dùng)
    // ======================
    public static final String[] ADMIN_GET = {
            "/api/admin/users/all",  // 👈 Danh sách toàn bộ User
            "/api/admin/**",
            "/api/inventory/**",
            "/api/logs/all/**"
    };

    public static final String[] ADMIN_POST = {
            "/api/admin/**",
            "/api/inventory/**"
    };

    public static final String[] ADMIN_PUT = {
            "/api/admin/users/toggle-status/**", // 👈 Khóa/Mở khóa User
            "/api/admin/**",
            "/api/inventory/**"
    };
    public static final String[] ADMIN_DELETE = {
            "/api/admin/users/delete/**", // 👈 Xóa User vĩnh viễn
            "/api/admin/**",
            "/api/inventory/**"
    };
}
