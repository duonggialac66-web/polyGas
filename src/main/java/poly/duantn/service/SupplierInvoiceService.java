package poly.duantn.service;

import poly.duantn.dto.SupplierInvoiceReconciliationResponse;
import poly.duantn.dto.SupplierInvoiceRequest;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.SupplierInvoiceStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Phase 5 - P5-2: Nghiệp vụ hóa đơn nhà cung cấp.
 *
 * <p>Quy trình: DRAFT → RECORDED → PAID; DRAFT/RECORDED → CANCELLED.
 * Hóa đơn RECORDED là công nợ phải trả; hủy bằng trạng thái, không xóa.</p>
 */
public interface SupplierInvoiceService {

    /**
     * Tạo hóa đơn. Nếu request có {@code goodsReceiptId} thì dựng dòng từ GRN
     * đã xác nhận; ngược lại tạo hóa đơn nhập tay theo {@code items}.
     */
    SupplierInvoice create(SupplierInvoiceRequest request, String username);

    /**
     * Ghi nhận hóa đơn vào công nợ phải trả (DRAFT → RECORDED).
     * Bắt buộc có lý do nếu tổng hóa đơn lệch GRN.
     */
    SupplierInvoice record(UUID invoiceId, String username);

    /**
     * Đánh dấu đã thanh toán NCC (RECORDED → PAID).
     */
    SupplierInvoice markPaid(UUID invoiceId, String username);

    /**
     * Hủy hóa đơn (trừ hóa đơn đã thanh toán).
     */
    SupplierInvoice cancel(UUID invoiceId, String reason, String username);

    SupplierInvoice getById(UUID invoiceId);

    List<SupplierInvoice> getAll(SupplierInvoiceStatus status,
                                 UUID supplierId,
                                 UUID goodsReceiptId,
                                 LocalDate fromDate,
                                 LocalDate toDate);

    /**
     * Danh sách hóa đơn đã ghi nhận nhưng chưa thanh toán = công nợ phải trả.
     */
    List<SupplierInvoice> getPayables(UUID supplierId);

    /**
     * Tổng công nợ phải trả của NCC (lọc theo supplierId nếu có).
     */
    double getPayableTotal(UUID supplierId);

    /**
     * Đối chiếu tổng tiền trước thuế của hóa đơn với GRN nguồn.
     */
    SupplierInvoiceReconciliationResponse reconcile(UUID invoiceId);
}
