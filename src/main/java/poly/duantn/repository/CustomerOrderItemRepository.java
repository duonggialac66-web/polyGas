package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerOrderItemEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerOrderItemRepository extends JpaRepository<CustomerOrderItemEntity, UUID> {

    /**
     * Lấy danh sách chi tiết sản phẩm theo ID đơn hàng
     */
    List<CustomerOrderItemEntity> findByCustomerOrderId(UUID customerOrderId);

    /**
     * Xóa toàn bộ chi tiết sản phẩm thuộc một đơn hàng
     */
    void deleteByCustomerOrderId(UUID customerOrderId);

    /**
     * Kiểm tra loại bình đã có trong đơn hàng khách chưa
     */
    boolean existsByInventoryId(UUID inventoryId);
}
