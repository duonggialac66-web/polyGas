package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.PurchaseOrderItem;

import java.util.List;
import java.util.UUID;

@Repository
public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, UUID> {

    /**
     * Lấy danh sách chi tiết mặt hàng của một đơn đặt hàng NCC
     */
    List<PurchaseOrderItem> findByPurchaseOrderId(UUID purchaseOrderId);

    /**
     * Kiểm tra loại bình đã có trong đơn đặt hàng NCC chưa
     */
    boolean existsByInventoryId(UUID inventoryId);
}
