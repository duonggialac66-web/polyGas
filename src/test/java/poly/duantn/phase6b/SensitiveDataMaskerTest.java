package poly.duantn.phase6b;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import poly.duantn.entity.Inventory;
import poly.duantn.dto.InventoryResponse;
import poly.duantn.security.SensitiveDataMasker;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 6B - P6B-7: Kiểm thử che dữ liệu nhạy cảm (P6B-6).
 */
class SensitiveDataMaskerTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWith(String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", "n/a",
                        java.util.Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList()));
    }

    @Test
    @DisplayName("TC-P6B-22: Shipper không có COST_VIEW → giá vốn bị ẩn")
    void shipperCannotSeeCost() {
        authenticateWith("ROLE_SHIPPER", "PERM_DELIVERY_RESULT_UPDATE");

        InventoryResponse response = InventoryResponse.fromEntity(Inventory.builder()
                .id(UUID.randomUUID())
                .containerType("Bình 12kg")
                .fullQuantity(10)
                .emptyQuantity(2)
                .warningThreshold(3)
                .costPrice(250_000.0)
                .build());

        assertNull(response.getCostPrice());
    }

    @Test
    @DisplayName("TC-P6B-23: Có COST_VIEW → thấy giá vốn")
    void accountantCanSeeCost() {
        authenticateWith("ROLE_ACCOUNTANT", "PERM_COST_VIEW");

        assertEquals(250_000.0, SensitiveDataMasker.maskCost(250_000.0));
    }

    @Test
    @DisplayName("TC-P6B-24: OWNER luôn thấy dữ liệu tài chính")
    void ownerSeesEverything() {
        authenticateWith("ROLE_OWNER");

        assertEquals(120_000.0, SensitiveDataMasker.maskCost(120_000.0));
        assertEquals(80_000.0, SensitiveDataMasker.maskProfit(80_000.0));
    }

    @Test
    @DisplayName("TC-P6B-25: Thiếu PROFIT_VIEW → lợi nhuận bị ẩn")
    void profitHiddenWithoutPermission() {
        authenticateWith("ROLE_WAREHOUSE", "PERM_INVENTORY_VIEW");

        assertNull(SensitiveDataMasker.maskProfit(1_000_000.0));
    }

    @Test
    @DisplayName("TC-P6B-26: Không có ngữ cảnh xác thực → giữ nguyên dữ liệu")
    void noAuthenticationKeepsData() {
        assertEquals(99_000.0, SensitiveDataMasker.maskCost(99_000.0));
        assertEquals(50_000.0, SensitiveDataMasker.maskProfit(50_000.0));
    }

    @Test
    @DisplayName("TC-P6B-27: Giá trị null vẫn null")
    void nullStaysNull() {
        authenticateWith("ROLE_SHIPPER");
        assertNull(SensitiveDataMasker.maskCost(null));
        assertNull(SensitiveDataMasker.maskProfit(null));
    }
}
