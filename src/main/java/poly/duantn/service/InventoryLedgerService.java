package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.StockLedgerEntry;
import poly.duantn.entity.User;
import poly.duantn.repository.StockLedgerRepository;

/**
 * Ghi nhật ký biến động tồn kho cho các nghiệp vụ giao hàng / bàn giao ca.
 * Chạy trong transaction hiện tại của nghiệp vụ gọi đến để luôn đồng bộ với số tồn kho.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryLedgerService {

    public static final String SIDE_FULL = "FULL";
    public static final String SIDE_EMPTY = "EMPTY";

    public static final String TYPE_SALE = "SALE";
    public static final String TYPE_SHIFT_HANDOVER = "SHIFT_HANDOVER";
    public static final String TYPE_SHIFT_RETURN = "SHIFT_RETURN";
    public static final String TYPE_SHIFT_ADJUST = "SHIFT_ADJUST";

    private final StockLedgerRepository stockLedgerRepository;

    /**
     * Ghi một dòng nhật ký kho. Bỏ qua nếu không có biến động hoặc thiếu dữ liệu bắt buộc.
     */
    public void record(Inventory inventory, User actor, String transactionType, String stockSide,
                       int changeQty, int beforeQty, int afterQty, String referenceCode, String note) {
        if (inventory == null || actor == null || changeQty == 0) {
            return;
        }
        try {
            StockLedgerEntry entry = StockLedgerEntry.builder()
                    .inventory(inventory)
                    .performedBy(actor)
                    .transactionType(transactionType)
                    .stockSide(stockSide)
                    .changeQty(changeQty)
                    .beforeQty(beforeQty)
                    .afterQty(afterQty)
                    .referenceCode(referenceCode != null && referenceCode.length() > 100
                            ? referenceCode.substring(0, 100) : referenceCode)
                    .note(note != null && note.length() > 500 ? note.substring(0, 500) : note)
                    .build();
            stockLedgerRepository.save(entry);
        } catch (Exception ex) {
            // Ghi log rồi ném lại để transaction nghiệp vụ rollback đồng bộ với tồn kho
            log.warn("Không ghi được nhật ký kho cho {} {}: {}", transactionType, referenceCode, ex.getMessage());
            throw ex;
        }
    }
}
