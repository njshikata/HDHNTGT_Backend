package com.example.demo.chucnnang.ESP_2;

import com.example.demo.chucnnang.ESP_2.dto.HomeDisplayResponse;
import com.example.demo.chucnnang.ESP_2.dto.HomeSyncRequest;
import com.example.demo.chucnnang.ESP_2.dto.LightCommandRequest;
import com.example.demo.chucnnang.ESP_2.dto.OledTextRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/home")
public class HomeController {
    @Autowired
    private HomeService homeService;

    // ESP32 gọi cái này để đẩy Nhiệt độ/Độ ẩm lên (Mỗi 5-10s)
    @PostMapping("/sync")
    public ResponseEntity<String> syncEnv(@RequestBody HomeSyncRequest request) {
        homeService.syncEnvironment(request);
        return ResponseEntity.ok("Sync OK");
    }

    // App Flutter gọi cái này để Bật/Tắt đèn trắng
    @PutMapping("/light")
    public ResponseEntity<String> controlLight(@RequestBody LightCommandRequest request) {
        homeService.updateLight(request);
        return ResponseEntity.ok("Đèn đã chuyển thành: " + request.getCommand());
    }

    // ESP32 gọi cái này (Pull) để lấy chữ hiện OLED và trạng thái Đèn
    @GetMapping("/{mac}/display")
    public ResponseEntity<HomeDisplayResponse> getDisplay(@PathVariable String mac) {
        return ResponseEntity.ok(homeService.getDisplayAndLight(mac));
    }
    // Thêm endpoint này vào HomeController.java của bác
    @PutMapping("/oled")
    public ResponseEntity<String> changeOledText(@RequestBody OledTextRequest request) {
        homeService.updateOledText(request);
        return ResponseEntity.ok("Đã gửi nội dung lên màn hình OLED thành công!");
    }
}
