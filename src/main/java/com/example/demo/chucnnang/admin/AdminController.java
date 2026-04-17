package com.example.demo.chucnnang.admin;

import com.example.demo.chucnnang.admin.DTO_quanLy.UserAdminResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @GetMapping("/all")
    public ResponseEntity<List<UserAdminResponse>> getAll() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    // --- ENDPOINT MỚI: ADMIN CÀI ĐẶT QUYỀN NHẬN MAIL CHO USER ---
    // Ví dụ: PUT /api/admin/users/permissions/1?intruder=true&asset=false
    @PutMapping("/permissions/{id}")
    public ResponseEntity<String> updatePermissions(
            @PathVariable Long id,
            @RequestParam boolean intruder,
            @RequestParam boolean asset,
            @RequestParam boolean door) { // Nhận thêm tham số thứ 3
        adminService.updateMailPermissions(id, intruder, asset, door);
        return ResponseEntity.ok("VIP LOG: Đã cập nhật 3 quyền nhận mail cho User " + id);
    }

    @PutMapping("/toggle-status/{id}")
    public ResponseEntity<String> toggleStatus(@PathVariable Long id) {
        adminService.toggleUserStatus(id);
        return ResponseEntity.ok("VIP LOG: Cập nhật trạng thái thành công!");
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ResponseEntity.ok("VIP LOG: Đã xóa User " + id);
    }
}