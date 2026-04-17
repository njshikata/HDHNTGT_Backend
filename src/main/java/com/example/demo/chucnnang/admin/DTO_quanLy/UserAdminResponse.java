package com.example.demo.chucnnang.admin.DTO_quanLy;

import lombok.Builder;
import lombok.Data;
import java.util.Set;

@Data
@Builder
public class UserAdminResponse {
    private Long id;
    private String username;
    private String fullName;
    private String gmail;
    private Boolean enabled;
    private Set<String> roles;

    // 💡 BÁC PHẢI CÓ ĐỦ 3 CÁI NÀY
    private Boolean isIntruderMailEnabled;
    private Boolean isAssetMailEnabled;
    private Boolean isDoorMailEnabled;     // <-- Thêm cái này
}