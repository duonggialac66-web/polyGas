package poly.duantn.service;

import poly.duantn.dto.EmptyShellPurchaseRequest;
import poly.duantn.dto.EmptyShellPurchaseResponse;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ mua vỏ bình rỗng: cộng tồn vỏ, ghi nhận chi phí và công nợ NCC.
 */
public interface EmptyShellPurchaseService {

    EmptyShellPurchaseResponse create(EmptyShellPurchaseRequest request, String username);

    /**
     * Mua vỏ phát sinh khi xác nhận phiếu nhận hàng NCC:
     * tạo phiếu mua vỏ gắn GRN, cộng tồn vỏ rỗng và cộng dồn tiền vào hóa đơn NCC của GRN.
     */
    EmptyShellPurchaseResponse createFromGoodsReceipt(GoodsReceiptNote goodsReceipt,
                                                      Inventory inventory,
                                                      Supplier supplier,
                                                      int quantity,
                                                      double unitPrice,
                                                      String note,
                                                      User createdBy);

    List<EmptyShellPurchaseResponse> getAll(LocalDate fromDate, LocalDate toDate, UUID supplierId);

    EmptyShellPurchaseResponse getById(UUID id);
}
