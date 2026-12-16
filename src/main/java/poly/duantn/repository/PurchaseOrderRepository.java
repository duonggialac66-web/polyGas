package poly.duantn.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    /**
     * Khóa bi quan dòng PO khi duyệt / ghi nhận phản hồi NCC
     * để tránh 2 request đồng thời tạo trùng đợt giao hoặc phản hồi.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PurchaseOrder p WHERE p.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") UUID id);

    /**
     * Tìm đơn đặt hàng NCC theo mã đơn (order_code)
     */
    Optional<PurchaseOrder> findByOrderCode(String orderCode);

    /**
     * Kiểm tra mã đơn đặt hàng NCC đã tồn tại hay chưa
     */
    boolean existsByOrderCode(String orderCode);

    /**
     * Lấy danh sách đơn đặt hàng theo nhà cung cấp, sắp xếp ngày đặt mới nhất lên đầu
     */
    List<PurchaseOrder> findBySupplierIdOrderByOrderDateDesc(UUID supplierId);

    /**
     * Lọc đơn đặt hàng theo trạng thái
     */
    List<PurchaseOrder> findByStatusOrderByOrderDateDesc(PurchaseOrderStatus status);

    /**
     * Kiểm tra nhà cung cấp đã có đơn đặt hàng nào chưa
     */
    boolean existsBySupplierId(UUID supplierId);
}
