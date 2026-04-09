package com.example.demo.securyty;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Component
public class JwtUtil {

    @Value("${jwt.secret:SecurityVipSmartHome2026BySagariProject}")
    private String jwtSecret;

    private SecretKey getSigningKey() {
        // Sử dụng StandardCharsets.UTF_8 để tránh lỗi font chữ trên các hệ điều hành khác nhau
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    // =============================
    // 🔑 TẠO TOKEN (Sửa signWith)
    // =============================
    public String generateToken(Long userId, String username, List<String> roles) {
        return Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("roles", roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // 24h
                .signWith(getSigningKey()) // Phiên bản mới tự nhận diện thuật toán từ Key
                .compact();
    }

    // =============================
    // 🔍 PARSE CLAIMS (Sửa parserBuilder)
    // =============================
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey()) // Thay cho setSigningKey
                .build()
                .parseSignedClaims(token)    // Thay cho parseClaimsJws
                .getPayload();               // Thay cho getBody
    }

    public boolean isTokenExpired(String token) {
        try {
            return extractAllClaims(token).getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }
}