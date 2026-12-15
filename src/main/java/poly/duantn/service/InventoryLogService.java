package poly.duantn.service;

import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;

import java.util.UUID;

/**
 * Phase 1 - P1-4: Truy vấn (read-only) nhật ký kho.
 * Tách khỏi controller để giữ controller mỏng và không gọi repository trực tiếp.
 */
public interface InventoryLogService {

    /**
     * Tra cứu nhật ký kho có lọc + phân trang.
     *
     * @throws poly.duantn.exception.BadRequestException khi khoảng ngày không hợp lệ
     */
    PageResponse<InventoryTransactionResponse> search(InventoryLogFilterRequest filter);

    /**
     * Lấy chi tiết một giao dịch kho.
     *
     * @throws poly.duantn.exception.ResourceNotFoundException khi không tồn tại
     */
    InventoryTransactionResponse getById(UUID id);
}
