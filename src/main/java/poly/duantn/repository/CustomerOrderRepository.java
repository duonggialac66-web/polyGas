package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.enums.CustomerOrderStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerOrderRepository extends JpaRepository<CustomerOrderEntity, UUID> {

    /**
     * Tìm đơn đặt hàng theo mã đơn (orderCode)
     */
    Optional<CustomerOrderEntity> findByOrderCode(String orderCode);

    /**
     * Kiểm tra mã đơn đã tồn tại chưa
     */
    boolean existsByOrderCode(String orderCode);

    /**
     * Lấy toàn bộ đơn hàng sắp xếp mới nhất trước
     */
    List<CustomerOrderEntity> findAllByOrderByCreatedAtDesc();

    /**
     * Lấy danh sách đơn đặt hàng của một khách hàng
     */
    List<CustomerOrderEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    /**
     * Lấy danh sách đơn hàng được phân công cho một nhân viên giao hàng
     */
    List<CustomerOrderEntity> findByAssignedEmployeeIdOrderByCreatedAtDesc(UUID employeeId);

    /**
     * Lọc danh sách đơn hàng theo trạng thái
     */
    List<CustomerOrderEntity> findByStatusOrderByCreatedAtDesc(CustomerOrderStatus status);

    /**
     * Lấy danh sách đơn hàng theo trạng thái kèm JOIN FETCH items.inventory
     */
    @EntityGraph(attributePaths = {"customer", "items", "items.inventory"})
    @Query("SELECT o FROM CustomerOrderEntity o WHERE o.status = :status ORDER BY o.createdAt DESC")
    List<CustomerOrderEntity> findByStatusWithDetails(@Param("status") CustomerOrderStatus status);

    /**
     * Đếm số đơn hàng được tạo trong khoảng thời gian (Dashboard hôm nay)
     */
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    /**
     * Đếm số đơn đang trong tay shipper (ASSIGNED / DELIVERING) — dùng cho màn bản đồ GPS
     */
    long countByAssignedEmployeeIdAndStatusIn(UUID employeeId, Collection<CustomerOrderStatus> statuses);
}
