package org.example.yci_web.Controller;

import org.example.yci_web.Service.SiteSettingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class SiteSettingController {

    @Autowired
    private SiteSettingService siteSettingService;

    /**
     * Public API — frontend dùng để lấy link Zalo, v.v.
     * Chỉ trả về các key an toàn (không trả secret).
     */
    @GetMapping("/api/site-setting")
    public ResponseEntity<Map<String, String>> getPublic() {
        Map<String, String> all = siteSettingService.getAll();
        // Lọc chỉ trả key public (prefix "public_")
        Map<String, String> pub = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (e.getKey().startsWith("public_")) {
                pub.put(e.getKey(), e.getValue());
            }
        }
        return ResponseEntity.ok(pub);
    }

    /** Admin: lấy toàn bộ settings */
    @GetMapping("/api/admin/site-setting")
    public ResponseEntity<Map<String, String>> getAll() {
        return ResponseEntity.ok(siteSettingService.getAll());
    }

    /** Admin: cập nhật hàng loạt qua body JSON { "public_zalo_link": "https://..." } */
    @PutMapping("/api/admin/site-setting")
    public ResponseEntity<Map<String, String>> updateAll(@RequestBody Map<String, String> body) {
        siteSettingService.setAll(body);
        return ResponseEntity.ok(siteSettingService.getAll());
    }
}
