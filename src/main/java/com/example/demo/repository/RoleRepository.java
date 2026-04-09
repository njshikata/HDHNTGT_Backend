package com.example.demo.repository;

import com.example.demo.enity.Role;
import com.example.demo.enity.enum_y.ERole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    // Tìm kiếm Role theo Enum (ADMIN/USER) để tự động khởi tạo dữ liệu
    Optional<Role> findByName(ERole name);
}
