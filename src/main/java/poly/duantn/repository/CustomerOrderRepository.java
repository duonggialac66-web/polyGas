package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.enums.CustomerOrderStatus;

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
     * Đếm số đơn đang trong tay shipper (ASSIGNED / DELIVERING) — dùng cho màn bản đồ GPS
     */
    long countByAssignedEmployeeIdAndStatusIn(UUID employeeId, Collection<CustomerOrderStatus> statuses);

    /**
     * Lấy danh sách đơn hàng thuộc một ca giao hàng (phiếu bàn giao)
     */
    List<CustomerOrderEntity> findByDeliveryShiftIdOrderByCreatedAtDesc(UUID deliveryShiftId);

    List<CustomerOrderEntity> findByDeliveryShiftId(UUID deliveryShiftId);

    /**
     * Kiểm tra ca giao còn đơn chưa hoàn tất (dùng khi shipper gửi báo cáo cuối ca)
     */
    boolean existsByDeliveryShiftIdAndStatusIn(UUID deliveryShiftId, Collection<CustomerOrderStatus> statuses);

    long countByDeliveryShiftIdAndStatus(UUID deliveryShiftId, CustomerOrderStatus status);
}
