package poly.duantn.service;

import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.enums.SettlementStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-2: Đối soát ca thu tiền COD của shipper.
 */
public interface CashSettlementService {

    /** Tạo (hoặc mở lại) phiếu đối soát cho shipper trong ngày. */
    CashSettlement createSettlement(UUID shipperId, LocalDate settlementDate, String note, String username);

    /** Ghi nhận số tiền thực nộp và tính chênh lệch. */
    CashSettlement reconcile(UUID settlementId, Double actualAmount, String reason, String username);

    /** Kế toán/quản lý xác nhận đối soát. */
    CashSettlement confirm(UUID settlementId, String username);

    /** Từ chối đối soát kèm lý do. */
    CashSettlement reject(UUID settlementId, String reason, String username);

    CashSettlement getById(UUID settlementId);

    List<CashSettlement> search(SettlementStatus status, LocalDate fromDate, LocalDate toDate);
}
