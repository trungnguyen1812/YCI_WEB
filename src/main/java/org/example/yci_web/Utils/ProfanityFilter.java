package org.example.yci_web.Utils;

import jakarta.annotation.PostConstruct;
import org.example.yci_web.Entity.BannedWordEntity;
import org.example.yci_web.Repository.BannedWordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Bộ lọc từ khiếm nhã tiếng Việt.
 *
 * - Load từ bảng `banned_words` khi khởi động, cache trong RAM.
 * - Reload bằng cách gọi reload() sau khi thêm/xóa từ.
 * - Tất cả từ cấm được normalize (bỏ dấu, lowercase) trước khi so sánh.
 * - Seed danh sách mặc định nếu bảng rỗng.
 */
@Service
public class ProfanityFilter {

    @Autowired
    private BannedWordRepository repo;

    /** Cache từ cấm đã normalize — dùng CopyOnWriteArrayList để thread-safe */
    private final List<String> cache = new CopyOnWriteArrayList<>();

    // ── Patterns ─────────────────────────────────────────────
    private static final Pattern LEET    = Pattern.compile("[!@#$%^&*|_+=/\\\\0]");
    private static final Pattern NON_AZ  = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern SPACES  = Pattern.compile("\\s+");

    // ── Seed mặc định (đã lowercase không dấu) ───────────────
    // Quy tắc: ghi dạng normalize — bỏ dấu, lowercase
    // VD: "đĩ" → bỏ dấu → "di", "địt" → "dit", "mẹ" → "me"
    private static final List<String> DEFAULT_WORDS = Arrays.asList(

        // ── Nhóm "địt / đĩ / đụ" và biến thể ───────────────
        "dit", "di me", "di mat", "di con", "di cha",
        "con di", "thang di", "du me", "du mat", "du cha",
        "du con", "duma", "dumat",

        // ── Nhóm "bộ phận" ───────────────────────────────────
        "cac", "con cac", "buoi", "lon", "cai lon",
        "mu lon", "lo lon", "nhu lon",

        // ── Nhóm chửi "mẹ / má" ──────────────────────────────
        "dit me", "dit may", "di me may",
        "con me may", "thang me may",
        "me may", "ma may",

        // ── Viết tắt phổ biến ────────────────────────────────
        "dm", "dmm", "dcm", "dkm", "dkml",
        "clgt", "vl", "wtf", "stfu", "kys",

        // ── Chửi xúc phạm ────────────────────────────────────
        "do ngu", "ngu xuan", "ngu si", "thang ngu", "con ngu",
        "thang kho", "con kho", "do cho", "thang cho", "con cho",
        "suc vat", "thu vat", "do suc vat",
        "chet di", "chet me", "chet cha",
        "cho chet", "di chet",

        // ── Tiếng Anh cơ bản ─────────────────────────────────
        "fuck", "fucker", "fucking", "fck", "fuk",
        "shit", "bitch", "asshole", "cunt",
        "dick", "cock", "pussy", "bastard",
        "whore", "motherfucker"
    );

    @PostConstruct
    public void init() {
        // Seed nếu bảng rỗng
        if (repo.count() == 0) {
            for (String w : DEFAULT_WORDS) {
                String normalized = normalizeStatic(w);
                if (!normalized.isBlank() && !repo.existsByWord(normalized)) {
                    BannedWordEntity e = new BannedWordEntity();
                    e.setWord(normalized);
                    repo.save(e);
                }
            }
        }
        reload();
    }

    /** Tải lại cache từ DB — gọi sau mỗi lần thêm/xóa từ */
    public void reload() {
        cache.clear();
        repo.findAll().forEach(e -> cache.add(e.getWord()));
    }

    /** Thêm từ cấm mới (tự normalize trước khi lưu) */
    public String add(String raw) {
        String word = normalizeStatic(raw);
        if (word.isBlank()) return null;
        if (!repo.existsByWord(word)) {
            BannedWordEntity e = new BannedWordEntity();
            e.setWord(word);
            repo.save(e);
        }
        reload();
        return word;
    }

    /** Xóa từ cấm theo id */
    public boolean remove(Long id) {
        if (!repo.existsById(id)) return false;
        repo.deleteById(id);
        reload();
        return true;
    }

    /** Lấy toàn bộ danh sách (kèm id để admin quản lý) */
    public List<BannedWordEntity> getAll() {
        return repo.findAll(org.springframework.data.domain.Sort.by("word"));
    }

    // ── Kiểm tra ─────────────────────────────────────────────

    public boolean containsProfanity(String text) {
        if (text == null || text.isBlank()) return false;
        String n = normalizeStatic(text);
        for (String banned : cache) {
            if (n.contains(banned)) return true;
        }
        return false;
    }

    public String firstMatch(String text) {
        if (text == null || text.isBlank()) return null;
        String n = normalizeStatic(text);
        for (String banned : cache) {
            if (n.contains(banned)) return banned;
        }
        return null;
    }

    // ── Normalize (static để dùng lúc seed) ──────────────────

    public static String normalizeStatic(String text) {
        if (text == null || text.isBlank()) return "";
        String s = text.toLowerCase();
        // xóa ký tự leet trước khi bỏ dấu
        s = LEET.matcher(s).replaceAll("");
        // NFD → bỏ combining marks (dấu tiếng Việt)
        s = Normalizer.normalize(s, Normalizer.Form.NFD);
        s = s.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        // bỏ ký tự không phải a-z, 0-9, khoảng trắng
        s = NON_AZ.matcher(s).replaceAll(" ");
        // thu gọn khoảng trắng
        s = SPACES.matcher(s).replaceAll(" ").trim();
        return s;
    }
}
