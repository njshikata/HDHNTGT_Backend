package com.example.demo.enity;

import com.example.demo.enity.enum_y.ERole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor  // Bắt buộc có khi dùng JPA [cite: 46]
@AllArgsConstructor // Cần thiết để Builder hoạt động
@Builder            // Sửa lỗi 'Cannot resolve method builder'
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ERole name; // ROLE_ADMIN, ROLE_USER [cite: 33]
}