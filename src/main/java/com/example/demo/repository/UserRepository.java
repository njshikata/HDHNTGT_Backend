package com.example.demo.repository;

import com.example.demo.enity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Boolean existsByUsername(String username);
    // Thêm hàm này để fix lỗi trùng Gmail
    Boolean existsByGmail(String gmail);
}