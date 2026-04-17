package com.example.demo.enity;

import jakarta.persistence.*;
import lombok.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    private String fullName;
    @Column(unique = true, nullable = false)
    private String gmail;

    private Boolean enabled = true; // Bỏ xác thực Gmail theo yêu cầu

    // Quan hệ Many-to-Many để phân quyền truy cập tài nguyên (Chương 4)
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();
    // User.java
    @Column(name = "is_intruder_mail_enabled")
    private Boolean isIntruderMailEnabled = false; // Quyền nhận mail báo có người

    @Column(name = "is_asset_mail_enabled")
    private Boolean isAssetMailEnabled = false;    // Quyền nhận mail báo mất đồ
    // Thêm vào cuối class User
    @Column(name = "is_door_mail_enabled")
    private Boolean isDoorMailEnabled = false; // Quyền nhận mail báo sai Pass cửa
}