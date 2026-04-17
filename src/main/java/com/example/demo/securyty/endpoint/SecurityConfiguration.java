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
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfiguration {

    @Autowired
    private JwtAuthenticationFilter jwtFilter;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ❌ Vô hiệu hóa CSRF
                .csrf(csrf -> csrf.disable())

                // 🌐 Cấu hình CORS (Dùng Bean corsConfigurationSource bên dưới)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // ❌ Stateless Session (JWT)
                .sessionManagement(sess ->
                        sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // 🔐 QUY TẮC PHÂN QUYỀN
                .authorizeHttpRequests(auth -> auth
                        // 🔑 PHẢI CHO PHÉP OPTIONS (Để trình duyệt đi qua bước Pre-flight)
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // 1. Các Endpoint công khai (Auth, Sync, ESP32...)
                        .requestMatchers(HttpMethod.GET, Endpoints.PUBLIC_GET).permitAll()
                        .requestMatchers(HttpMethod.POST, Endpoints.PUBLIC_POST).permitAll()
                        .requestMatchers(HttpMethod.PUT, Endpoints.PUBLIC_PUT).permitAll()

                        // 2. Quyền User + Admin
                        .requestMatchers(HttpMethod.GET, Endpoints.USER_ADMIN_GET).hasAnyAuthority("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, Endpoints.USER_ADMIN_POST).hasAnyAuthority("USER", "ADMIN")

                        // 3. Quyền Admin Only
                        .requestMatchers(HttpMethod.GET, Endpoints.ADMIN_GET).hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, Endpoints.ADMIN_POST).hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, Endpoints.ADMIN_PUT).hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, Endpoints.ADMIN_DELETE).hasAuthority("ADMIN")

                        .anyRequest().authenticated()
                )
                .httpBasic(httpBasic -> httpBasic.disable());

        // 🛡️ Filter JWT
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // 🌐 BEAN CẤU HÌNH CORS CHI TIẾT
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();

        // Cho phép các nguồn cụ thể (Thêm IP VPS của bạn vào đây)
        cfg.setAllowedOriginPatterns(List.of(
                "http://localhost:*",
                "http://127.0.0.1:*",
                "http://160.187.229.160",      // Cho phép Flutter Web truy cập
                "http://160.187.229.160:80",   // Port 80 mặc định
                "*"                            // Mở rộng tối đa khi đang dev
        ));

        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));

        // Quan trọng: Nếu setAllowCredentials(true) thì không được dùng dấu "*" đơn lẻ trong setAllowedOrigins
        cfg.setAllowCredentials(true);
        cfg.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}