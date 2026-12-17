package org.example.yci_web.Service;

import org.example.yci_web.Entity.SiteSettingEntity;
import org.example.yci_web.Repository.SiteSettingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SiteSettingService {

    @Autowired
    private SiteSettingRepository repo;

    /** Trả về tất cả settings dạng Map<key, value> */
    public Map<String, String> getAll() {
        Map<String, String> map = new HashMap<>();
        for (SiteSettingEntity e : repo.findAll()) {
            map.put(e.getSettingKey(), e.getSettingValue());
        }
        return map;
    }

    /** Lấy 1 giá trị theo key, trả về null nếu không tồn tại */
    public String get(String key) {
        return repo.findById(key).map(SiteSettingEntity::getSettingValue).orElse(null);
    }

    /** Upsert (thêm hoặc cập nhật) 1 setting */
    public void set(String key, String value, String description) {
        SiteSettingEntity entity = repo.findById(key).orElse(new SiteSettingEntity());
        entity.setSettingKey(key);
        entity.setSettingValue(value);
        if (description != null) entity.setDescription(description);
        repo.save(entity);
    }

    /** Upsert hàng loạt từ Map */
    public void setAll(Map<String, String> values) {
        List<SiteSettingEntity> all = repo.findAll();
        Map<String, SiteSettingEntity> existing = new HashMap<>();
        for (SiteSettingEntity e : all) existing.put(e.getSettingKey(), e);

        for (Map.Entry<String, String> entry : values.entrySet()) {
            SiteSettingEntity entity = existing.getOrDefault(entry.getKey(), new SiteSettingEntity());
            entity.setSettingKey(entry.getKey());
            entity.setSettingValue(entry.getValue());
            repo.save(entity);
        }
    }
}
