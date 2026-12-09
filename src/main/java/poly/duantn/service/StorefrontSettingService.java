package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.StorefrontSetting;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.StorefrontSettingRepository;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Nội dung cổng khách hàng (ảnh + chữ) do ADMIN cấu hình.
 * - DB chỉ lưu khóa nào đã được sửa; khóa còn lại rơi về DEFAULTS
 * - Chỉ nhận các khóa nằm trong DEFAULTS để tránh ghi rác
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StorefrontSettingService {

    private static final int MAX_VALUE_LENGTH = 2000;

    private final StorefrontSettingRepository repository;

    /** Nội dung mặc định của cổng khách hàng (ảnh nằm trong frontend/public/storefront) */
    public static final Map<String, String> DEFAULTS = buildDefaults();

    private static Map<String, String> buildDefaults() {
        Map<String, String> map = new LinkedHashMap<>();

        map.put("brand.name", "PolyGas");
        map.put("brand.tagline", "Gas tận bếp");

        // Đoạn 1 — mặt tiền cửa hàng
        map.put("hero.eyebrow", "Cửa hàng gas khu phố · từ 2009");
        map.put("hero.titleTop", "Gas tận");
        map.put("hero.titleBottom", "bếp.");
        map.put("hero.note", "Bình chính hãng, tem kiểm định, giao trong 2 giờ nội thành.");
        map.put("hero.image", "/storefront/hero.png");

        // Đoạn 2 — quy trình an toàn
        map.put("safety.eyebrow", "Quy trình an toàn");
        map.put("safety.title", "Không bình nào rời kho khi chưa qua ba bước.");
        map.put("safety.image", "/storefront/safety.png");
        map.put("safety.step1.title", "Soap test tìm rò rỉ");
        map.put("safety.step1.desc", "Xịt nước xà phòng quanh van và thân bình, bọt không sủi mới cho xuất kho.");
        map.put("safety.step2.title", "Cân đủ ký");
        map.put("safety.step2.desc", "Cân điện tử từng bình, số ký ghi thẳng lên phiếu giao cho khách.");
        map.put("safety.step3.title", "Dán tem niêm phong");
        map.put("safety.step3.desc", "Dán tem kiểm định còn hạn, shipper gọi trước khi tới và thu vỏ tại chỗ.");

        // Đoạn 3 — mặt hàng & danh sách bình gas trưng bày trên vòng xoay 3D
        map.put("products.eyebrow", "Mặt hàng");
        map.put("products.title", "Chọn bình gas.");
        map.put("products.note", "Giá lấy trực tiếp từ hệ thống kho, cập nhật trong ngày.");
        map.put("products.image", "/storefront/cylinders.png");
        map.put("products.featuredIds", "");

        // Đoạn 4 — liên hệ & địa chỉ
        map.put("contact.eyebrow", "Ghé cửa hàng");
        map.put("contact.title", "Ghé chơi, hoặc gọi là có.");
        map.put("contact.address", "Số 12 Trần Phú, Phường Lộc Thọ, TP. Nha Trang");
        map.put("contact.hotline", "1900 6868");
        map.put("contact.hours", "06:30 – 20:00 hằng ngày");
        map.put("contact.note", "Giao trong nội thành 2 giờ · Đổi vỏ tận nơi · Bình có tem kiểm định");
        map.put("contact.mapsUrl", "https://maps.google.com/?q=12+Tran+Phu+Nha+Trang");
        map.put("contact.image", "/storefront/contact.png");

        map.put("footer.note", "PolyGas · Cửa hàng gas khu phố");
        return Collections.unmodifiableMap(map);
    }

    /** Nội dung hiện tại = mặc định + các khóa đã được ADMIN sửa */
    public Map<String, String> getContent() {
        Map<String, String> content = new LinkedHashMap<>(DEFAULTS);
        repository.findAll().forEach(setting -> {
            if (setting.getSettingValue() != null && !setting.getSettingValue().isBlank()
                    && DEFAULTS.containsKey(setting.getSettingKey())) {
                content.put(setting.getSettingKey(), setting.getSettingValue());
            }
        });
        return content;
    }

    /** Lưu nội dung; khóa lạ bị bỏ qua, giá trị bị cắt ở 2000 ký tự */
    @Transactional
    public Map<String, String> updateContent(Map<String, String> payload) {
        if (payload == null || payload.isEmpty()) {
            throw new BadRequestException("Không có nội dung nào để lưu");
        }

        int saved = 0;
        for (Map.Entry<String, String> entry : payload.entrySet()) {
            String key = entry.getKey();
            if (!DEFAULTS.containsKey(key)) {
                continue;
            }
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (value.length() > MAX_VALUE_LENGTH) {
                value = value.substring(0, MAX_VALUE_LENGTH);
            }
            StorefrontSetting setting = repository.findById(key)
                    .orElseGet(() -> StorefrontSetting.builder().settingKey(key).build());
            setting.setSettingValue(value);
            repository.save(setting);
            saved++;
        }

        log.info("Đã cập nhật {} khóa cấu hình cổng khách hàng", saved);
        return getContent();
    }
}
