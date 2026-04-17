package com.example.demo.chucnnang.admin;

import com.example.demo.chucnnang.admin.DTO_quanLy.UserAdminResponse;
import com.example.demo.enity.User;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    // AdminService.java
    public List<UserAdminResponse> getAllUsers() {
        return userRepository.findAll().stream().map(user -> UserAdminResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .gmail(user.getGmail())
                .enabled(user.getEnabled())
                .roles(user.getRoles().stream().map(role -> role.getName().name()).collect(Collectors.toSet()))
                // 💡 Dùng logic check null để chắc chắn trả về true/false
                .isIntruderMailEnabled(Boolean.TRUE.equals(user.getIsIntruderMailEnabled()))
                .isAssetMailEnabled(Boolean.TRUE.equals(user.getIsAssetMailEnabled()))
                .build()).collect(Collectors.toList());
    }

    // Hàm Admin cấp/tước quyền nhận mail cho từng User
    @Transactional
    public void updateMailPermissions(Long userId, boolean intruder, boolean asset, boolean door) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsIntruderMailEnabled(intruder);
        user.setIsAssetMailEnabled(asset);
        user.setIsDoorMailEnabled(door); // Cập nhật quyền thứ 3
        userRepository.save(user);
    }

    // File: AdminService.java
    public List<String> getRecipientsByPermission(String alertType) {
        return userRepository.findAll().stream()
                .filter(u -> u.getEnabled() != null && u.getEnabled())
                .filter(u -> {
                    if ("INTRUDER".equals(alertType)) {
                        return Boolean.TRUE.equals(u.getIsIntruderMailEnabled());
                    } else if ("ASSET".equals(alertType)) {
                        return Boolean.TRUE.equals(u.getIsAssetMailEnabled());
                    } else if ("DOOR".equals(alertType)) { // <--- THÊM NHÁNH NÀY BÁC ƠI
                        return Boolean.TRUE.equals(u.getIsDoorMailEnabled());
                    }
                    return false;
                })
                .map(User::getGmail)
                .filter(gmail -> gmail != null && !gmail.isEmpty())
                .collect(Collectors.toList());
    }

    @Transactional
    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("VIP LOG: User không tồn tại!"));
        user.setEnabled(user.getEnabled() == null || !user.getEnabled());
        userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }
}