package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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
     * Lấy đơn nhập hàng theo trạng thái kèm JOIN FETCH supplier và items.inventory (phục vụ tính giá vốn & thống kê nhập)
     */
    @EntityGraph(attributePaths = {"supplier", "items", "items.inventory"})
    @Query("SELECT p FROM PurchaseOrder p WHERE p.status = :status ORDER BY p.orderDate DESC, p.createdAt DESC")
    List<PurchaseOrder> findByStatusWithDetailsOrderByOrderDateDesc(@Param("status") PurchaseOrderStatus status);

    /**
     * Kiểm tra nhà cung cấp đã có đơn đặt hàng nào chưa
     */
    boolean existsBySupplierId(UUID supplierId);
}
