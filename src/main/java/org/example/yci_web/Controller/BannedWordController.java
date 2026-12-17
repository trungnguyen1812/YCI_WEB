package org.example.yci_web.Controller;

import org.example.yci_web.Utils.ProfanityFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class BannedWordController {

    @Autowired
    private ProfanityFilter profanityFilter;

    /** Lấy toàn bộ danh sách từ cấm */
    @GetMapping("/api/admin/banned-words")
    public ResponseEntity<Object> getAll() {
        return ResponseEntity.ok(profanityFilter.getAll());
    }

    /** Thêm từ cấm (tự normalize) */
    @PostMapping("/api/admin/banned-words")
    public ResponseEntity<Object> add(@RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("word", "").trim();
        if (raw.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Từ không được để trống."));
        }
        String saved = profanityFilter.add(raw);
        return ResponseEntity.ok(Map.of("message", "Đã thêm: \"" + saved + "\"", "word", saved));
    }

    /** Xóa từ cấm theo id */
    @DeleteMapping("/api/admin/banned-words/{id}")
    public ResponseEntity<Object> remove(@PathVariable Long id) {
        boolean ok = profanityFilter.remove(id);
        if (!ok) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("message", "Đã xóa."));
    }

    /** Test nhanh 1 chuỗi xem có bị lọc không */
    @PostMapping("/api/admin/banned-words/test")
    public ResponseEntity<Object> test(@RequestBody Map<String, String> body) {
        String text  = body.getOrDefault("text", "");
        boolean hit  = profanityFilter.containsProfanity(text);
        String match = profanityFilter.firstMatch(text);
        String norm  = ProfanityFilter.normalizeStatic(text);
        return ResponseEntity.ok(Map.of(
                "hasProfanity", hit,
                "matchedWord",  match != null ? match : "",
                "normalized",   norm
        ));
    }
}
