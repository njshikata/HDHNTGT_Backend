package com.example.demo.securyty.endpoint;

import com.example.demo.securyty.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

@Configuration
public class SecurityConfiguration {

    @Autowired
    private JwtAuthenticationFilter jwtFilter;

    // 🔐 Mã hóa mật khẩu theo chuẩn BCrypt (Chương 4: Bảo mật tài nguyên)
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // ❌ Vô hiệu hóa CSRF vì chúng ta dùng JWT (Stateless)
                .csrf(csrf -> csrf.disable())

                // 🌐 Cấu hình CORS cho phép Frontend truy cập
                // 🌐 Cấu hình CORS linh hoạt hơn cho Flutter Web và Mobile
                .cors(cors -> cors.configurationSource(req -> {
                    CorsConfiguration cfg = new CorsConfiguration();

                    // Sử dụng AllowedOriginPatterns để hỗ trợ wildcard (*)
                    // và vẫn cho phép AllowCredentials(true)
                    cfg.setAllowedOriginPatterns(List.of(
                            "http://localhost:*",       // Cho phép tất cả các port trên localhost (Flutter Web)
                            "http://127.0.0.1:*",       // Cho phép tất cả các port trên IP local
                            "http://10.0.2.2:*",        // Cho phép Android Emulator
                            "*"                         // Hoặc dùng "*" nếu muốn mở hoàn toàn trong lúc Dev
                    ));

                    cfg.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
                    cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));
                    cfg.setAllowCredentials(true); // Quan trọng để gửi kèm Header/Cookie nếu cần
                    cfg.setMaxAge(3600L);
                    return cfg;
                }))

                // ❌ Không dùng Session (Stateless) - Giảm tải RAM Server (Chương 4)
                .sessionManagement(sess ->
                        sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // ======================
                // 🔐 QUY TẮC PHÂN QUYỀN
                // ======================
                .authorizeHttpRequests(auth -> auth
                        // Cho phép các yêu cầu OPTIONS (Pre-flight) đi qua
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // 1. Áp dụng các Endpoint công khai
                        .requestMatchers(HttpMethod.GET, Endpoints.PUBLIC_GET).permitAll()
                        .requestMatchers(HttpMethod.POST, Endpoints.PUBLIC_POST).permitAll()
                        .requestMatchers(HttpMethod.PUT, Endpoints.PUBLIC_PUT).permitAll()

                        // 2. Áp dụng cho cả User và Admin
                        .requestMatchers(HttpMethod.GET, Endpoints.USER_ADMIN_GET).hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, Endpoints.USER_ADMIN_POST).hasAnyRole("USER", "ADMIN")

                        // 3. Chỉ dành riêng cho Admin (Quản lý kho linh kiện & gỡ lỗi hệ thống)
                        .requestMatchers(HttpMethod.GET, Endpoints.ADMIN_GET).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, Endpoints.ADMIN_POST).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, Endpoints.ADMIN_PUT).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, Endpoints.ADMIN_DELETE).hasRole("ADMIN")

                        // Tất cả các yêu cầu còn lại phải xác thực mới được vào
                        .anyRequest().authenticated()
                )

                .httpBasic(httpBasic -> httpBasic.disable());

        // 🛡️ Thêm bộ lọc JWT vào trước bộ lọc xác thực mặc định
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
