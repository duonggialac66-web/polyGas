package poly.duantn.service;

import poly.duantn.dto.CloseShiftRequest;
import poly.duantn.dto.ShiftDataResponse;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.enums.SettlementStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-2: Đối soát ca thu tiền COD của shipper.
 * Phase X: Chốt ca nhân viên với tích hợp doanh thu/chi phí.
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

    // ============= Chốt ca nhân viên mới =============

    /**
     * Lấy dữ liệu ca làm việc của nhân viên (số đơn giao, tổng thu, tổng chi).
     * @param employeeId ID nhân viên
     * @param settlementDate Ngày đối soát
     * @return Thông tin ca làm việc
     */
    ShiftDataResponse getShiftData(UUID employeeId, LocalDate settlementDate);

    /**
     * Chốt ca nhân viên: lưu số tiền thực nộp, tính chênh lệch, ghi nhận vào doanh thu.
     * @param request Dữ liệu chốt ca (employeeId, settlementDate, actualSubmittedAmount, note)
     * @param username Tài khoản thực hiện
     * @return Phiếu chốt ca đã lưu
     */
    CashSettlement closeShift(CloseShiftRequest request, String username);
}
