package poly.duantn.service;

import poly.duantn.dto.StockLedgerSummaryResponse;
import poly.duantn.dto.StockTransactionResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Nhật ký kho: mọi thay đổi tồn bình đầy / vỏ rỗng đều phải đi qua service này.
 */
public interface StockTransactionService {

    /**
     * Ghi một dòng nhật ký kho cho đúng một chiều tồn kho (FULL hoặc EMPTY).
     * Bỏ qua khi không có thay đổi, kho chưa được lưu, hoặc không xác định được người thực hiện.
     */
    void recordChange(Inventory inventory,
                      StockTransactionType transactionType,
                      StockQuantityType quantityType,
                      int quantityBefore,
                      int quantityAfter,
                      String referenceId,
                      String notes);

    /**
     * Ghi nhật ký kho kèm liên kết Nhà cung cấp (dùng khi nhập hàng từ NCC).
     */
    void recordChange(Inventory inventory,
                      Supplier supplier,
                      StockTransactionType transactionType,
                      StockQuantityType quantityType,
                      int quantityBefore,
                      int quantityAfter,
                      String referenceId,
                      String notes);

    List<StockTransactionResponse> getLedger(UUID inventoryId,
                                             StockTransactionType transactionType,
                                             StockQuantityType quantityType,
                                             LocalDate from,
                                             LocalDate to,
                                             String keyword);

    List<StockLedgerSummaryResponse> getSummary(LocalDate from, LocalDate to);
}
