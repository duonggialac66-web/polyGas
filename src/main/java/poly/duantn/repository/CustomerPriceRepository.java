package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerPriceEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerPriceRepository extends JpaRepository<CustomerPriceEntity, UUID> {

    /**
     * Tìm giá riêng của một khách hàng đối với một loại bình gas cụ thể
     */
    Optional<CustomerPriceEntity> findByCustomerIdAndInventoryId(UUID customerId, UUID inventoryId);

    /**
     * Kiểm tra đã tồn tại cấu hình giá riêng cho cặp (khách hàng, loại bình) hay chưa
     */
    boolean existsByCustomerIdAndInventoryId(UUID customerId, UUID inventoryId);

    /**
     * Lấy toàn bộ bảng giá riêng của một khách hàng
     */
    List<CustomerPriceEntity> findByCustomerId(UUID customerId);

    /**
     * Lấy danh sách khách hàng được áp giá riêng cho một loại bình
     */
    List<CustomerPriceEntity> findByInventoryId(UUID inventoryId);
}
