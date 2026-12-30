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

        // Khu vực giao hàng nội ô
        map.put("delivery.innerCityOnly", "true");
        map.put("delivery.cityName", "TP. Nha Trang");
        map.put("delivery.depotLat", "12.2388");
        map.put("delivery.depotLng", "109.1967");
        map.put("delivery.maxRadiusKm", "15");
        map.put("delivery.allowedAreas", "Nha Trang, Lộc Thọ, Vĩnh Hải, Vĩnh Phước, Phước Tân, Phước Tiến, Tân Lập, Vạn Thạnh, Vạn Thắng, Xương Huân, Phương Sơn, Phương Sài, Vĩnh Nguyên, Vĩnh Thọ, Vĩnh Hòa, Vĩnh Ngọc, Vĩnh Hiệp, Vĩnh Thạnh, Phước Hải, Phước Long, Vĩnh Trung, Vĩnh Thái");
        map.put("delivery.outerKeywords", "ngoại thành,ngoại ô,ngoại tỉnh,huyện,thị xã,cam ranh,ninh hòa,diên khánh,vạn ninh,khánh vĩnh,khánh sơn,củ chi,hóc môn,bình chánh,cần giờ,nhà bè");

        map.put("footer.note", "PolyGas · Cửa hàng gas khu phố");
        return Collections.unmodifiableMap(map);
    }

    public record InnerCityValidationResult(String deliveryZone, Double distanceKm) {
    }

    /**
     * Kiểm tra địa chỉ & tọa độ có nằm trong phạm vi giao hàng nội ô đang cấu hình hay không.
     */
    public InnerCityValidationResult validateInnerCityDelivery(String deliveryAddress, Double latitude, Double longitude) {
        Map<String, String> content = getContent();
        boolean innerCityOnly = !"false".equalsIgnoreCase(
                content.getOrDefault("delivery.innerCityOnly", "true").trim());
        String cityName = content.getOrDefault("delivery.cityName", "Nội ô").trim();
        double maxRadiusKm = parseDoubleOrDefault(content.get("delivery.maxRadiusKm"), 15.0);
        Double distanceKm = null;

        if (latitude != null && longitude != null) {
            Double depotLat = parseDoubleNullable(content.get("delivery.depotLat"));
            Double depotLng = parseDoubleNullable(content.get("delivery.depotLng"));
            if (depotLat != null && depotLng != null) {
                double rawKm = haversineKm(depotLat, depotLng, latitude, longitude);
                distanceKm = Math.round(rawKm * 100.0) / 100.0;
                if (innerCityOnly && maxRadiusKm > 0 && distanceKm > maxRadiusKm) {
                    throw new BadRequestException(String.format(
                            "Vị trí giao hàng cách kho %.1f km, vượt phạm vi giao hàng nội ô tối đa %.1f km (%s).",
                            distanceKm, maxRadiusKm, cityName));
                }
            }
        }

        if (innerCityOnly && deliveryAddress != null) {
            String normalizedAddr = deliveryAddress.toLowerCase(java.util.Locale.ROOT);
            String outerRaw = content.getOrDefault("delivery.outerKeywords", "");
            if (!outerRaw.isBlank()) {
                for (String token : outerRaw.split(",")) {
                    String kw = token.trim().toLowerCase(java.util.Locale.ROOT);
                    if (!kw.isEmpty() && containsKeyword(normalizedAddr, kw)) {
                        throw new BadRequestException(String.format(
                                "Hệ thống chỉ giao hàng trong khu vực nội ô (%s). Địa chỉ '%s' nằm ngoài phạm vi nội ô (%s).",
                                cityName, deliveryAddress, token.trim()));
                    }
                }
            }
        }

        String zoneLabel = innerCityOnly
                ? (distanceKm != null
                    ? String.format("Nội ô %s (%.1f km)", cityName, distanceKm)
                    : "Nội ô " + cityName)
                : "Toàn khu vực";
        return new InnerCityValidationResult(zoneLabel, distanceKm);
    }

    private static boolean containsKeyword(String normalizedText, String keyword) {
        int idx = normalizedText.indexOf(keyword);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !Character.isLetterOrDigit(normalizedText.charAt(idx - 1));
            int end = idx + keyword.length();
            boolean rightOk = end >= normalizedText.length() || !Character.isLetterOrDigit(normalizedText.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            idx = normalizedText.indexOf(keyword, idx + 1);
        }
        return false;
    }

    private static Double parseDoubleNullable(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static double parseDoubleOrDefault(String raw, double fallback) {
        Double parsed = parseDoubleNullable(raw);
        return parsed != null ? parsed : fallback;
    }

    private static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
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
