package com.example.demo.chucnnang.login_register;

import com.example.demo.chucnnang.login_register.login.LoginRequest;
import com.example.demo.chucnnang.login_register.register.RegisterRequest;
import com.example.demo.securyty.JwtUtil;
import com.example.demo.enity.*;
import com.example.demo.enity.enum_y.ERole;
import com.example.demo.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class AuthService {

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private JwtUtil jwtUtil;

    // Tác vụ Đăng ký (Dùng RegisterRequest)
    @Transactional
    public String register(RegisterRequest request) {
        // 1. Kiểm tra trùng Username
        if (userRepository.existsByUsername(request.getUsername())) {
            return "Lỗi: Username đã tồn tại!";
        }

        // 2. Kiểm tra trùng Gmail (Fix tại đây)
        if (userRepository.existsByGmail(request.getGmail())) {
            return "Lỗi: Gmail này đã được sử dụng bởi tài khoản khác!";
        }

        // 3. Tạo User mới nếu mọi thứ OK
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .gmail(request.getGmail())
                .enabled(true)
                .build();

        Role userRole = roleRepository.findByName(ERole.USER)
                .orElseThrow(() -> new RuntimeException("Lỗi: Role USER chưa có trong DB!"));
        user.setRoles(Collections.singleton(userRole));

        userRepository.save(user);
        return "Đăng ký thành công!";
    }

    // Tác vụ Đăng nhập (Dùng LoginRequest)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Sai tài khoản hoặc mật khẩu!"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Sai tài khoản hoặc mật khẩu!");
        }

        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), roles);

        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .username(user.getUsername())
                .roles(roles)
                .build();
    }
}
