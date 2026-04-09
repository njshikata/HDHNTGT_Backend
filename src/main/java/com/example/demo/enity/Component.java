package com.example.demo.enity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "components")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Component {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;      // Ví dụ: "Cảm biến hồng ngoại cửa trước"
    private Integer pinNumber; // Chân GPIO tương ứng trên ESP32 [cite: 42]
    private String type;      // "SENSOR" (Đọc), "ACTUATOR" (Điều khiển)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    @JsonIgnore // Tránh lỗi vòng lặp vô tận khi gọi JSON
    private Device device;
}
