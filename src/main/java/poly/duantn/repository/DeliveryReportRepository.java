package poly.duantn.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.enums.PaymentStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface DeliveryReportRepository extends JpaRepository<DeliveryReport, UUID> {

    /**
     * Lấy danh sách báo cáo theo ngày và JOIN FETCH sẵn employee, inventory, customer
     * Tránh triệt để LazyInitializationException và lỗi N+1 Query
     */
    @EntityGraph(attributePaths = {"employee", "inventory", "customer"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.reportDate = :reportDate ORDER BY d.createdAt DESC")
    List<DeliveryReport> findAllByReportDateWithDetails(@Param("reportDate") LocalDate reportDate);

    /**
     * Lấy toàn bộ báo cáo có JOIN FETCH sẵn
     */
    @EntityGraph(attributePaths = {"employee", "inventory", "customer"})
    @Query("SELECT d FROM DeliveryReport d ORDER BY d.createdAt DESC")
    List<DeliveryReport> findAllWithDetails();

    /**
     * Lấy danh sách báo cáo giao gas của nhân viên trong ngày (tối ưu qua Index IX_DeliveryReports_Employee_Date)
     */
    List<DeliveryReport> findByEmployeeIdAndReportDate(UUID employeeId, LocalDate reportDate);

    /**
     * Lấy danh sách đơn theo trạng thái thanh toán (PAID hoặc DEBT)
     */
    List<DeliveryReport> findByPaymentStatus(PaymentStatus paymentStatus);

    /**
     * Lấy danh sách đơn nợ hoặc đã thanh toán của một nhân viên cụ thể
     */
    List<DeliveryReport> findByEmployeeIdAndPaymentStatus(UUID employeeId, PaymentStatus paymentStatus);

    /**
     * Lấy các đơn nợ (DEBT) của một khách hàng cụ thể
     */
    List<DeliveryReport> findByCustomerIdAndPaymentStatus(UUID customerId, PaymentStatus paymentStatus);

    /**
     * Lọc báo cáo giao hàng theo loại bình trong kho qua khóa ngoại inventory_id
     */
    List<DeliveryReport> findByInventoryId(UUID inventoryId);

    /**
     * Lọc báo cáo giao hàng trong khoảng thời gian
     */
    List<DeliveryReport> findByReportDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Lọc báo cáo giao hàng trong khoảng thời gian kèm JOIN FETCH đầy đủ chi tiết
     */
    @EntityGraph(attributePaths = {"employee", "inventory", "customer"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.reportDate BETWEEN :startDate AND :endDate ORDER BY d.reportDate DESC, d.createdAt DESC")
    List<DeliveryReport> findByReportDateBetweenWithDetails(@Param("startDate") LocalDate startDate,
                                                            @Param("endDate") LocalDate endDate);

    /**
     * Lấy lịch sử giao hàng của một khách hàng cụ thể kèm JOIN FETCH (mới nhất trước)
     */
    @EntityGraph(attributePaths = {"employee", "inventory", "customer"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.customer.id = :customerId ORDER BY d.reportDate DESC, d.createdAt DESC")
    List<DeliveryReport> findByCustomerIdWithDetails(@Param("customerId") UUID customerId);

    /**
     * Lấy danh sách phiếu theo trạng thái thanh toán kèm JOIN FETCH (tính tổng nợ Dashboard)
     */
    @EntityGraph(attributePaths = {"employee", "inventory", "customer"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.paymentStatus = :paymentStatus ORDER BY d.reportDate DESC, d.createdAt DESC")
    List<DeliveryReport> findByPaymentStatusWithDetails(@Param("paymentStatus") PaymentStatus paymentStatus);

    /**
     * Lọc báo cáo của nhân viên trong khoảng thời gian (dùng tổng hợp tháng)
     */
    List<DeliveryReport> findByEmployeeIdAndReportDateBetween(UUID employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Lấy báo cáo trong khoảng ngày kèm employee và inventory (tính hoa hồng hàng loạt không N+1)
     */
    @EntityGraph(attributePaths = {"employee", "inventory"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.reportDate >= :startDate AND d.reportDate <= :endDate")
    List<DeliveryReport> findAllByReportDateBetweenWithDetails(@Param("startDate") LocalDate startDate,
                                                               @Param("endDate") LocalDate endDate);

    /**
     * Lấy báo cáo của một nhân viên trong khoảng ngày kèm inventory (tính hoa hồng cá nhân)
     */
    @EntityGraph(attributePaths = {"employee", "inventory"})
    @Query("SELECT d FROM DeliveryReport d WHERE d.employee.id = :employeeId AND d.reportDate >= :startDate AND d.reportDate <= :endDate")
    List<DeliveryReport> findByEmployeeIdAndReportDateBetweenWithDetails(@Param("employeeId") UUID employeeId,
                                                                         @Param("startDate") LocalDate startDate,
                                                                         @Param("endDate") LocalDate endDate);

    /**
     * Tính tổng số tiền thực thu của nhân viên trong ngày (phục vụ đối soát tiền nộp cuối ca)
     */
    @Query("SELECT COALESCE(SUM(d.actualReceived), 0.0) FROM DeliveryReport d " +
           "WHERE d.employee.id = :employeeId AND d.reportDate = :reportDate")
    Double sumActualReceivedByEmployeeAndDate(@Param("employeeId") UUID employeeId,
                                             @Param("reportDate") LocalDate reportDate);

    /**
     * Đếm tổng số bình gas giao thành công theo loại bình của nhân viên trong tháng qua khóa ngoại d.inventory
     */
    @Query("SELECT COALESCE(SUM(d.quantity), 0) FROM DeliveryReport d " +
           "WHERE d.employee.id = :employeeId " +
           "AND d.inventory.containerType = :containerType " +
           "AND d.reportDate >= :startDate AND d.reportDate <= :endDate")
    Integer sumQuantityByEmployeeAndContainerTypeAndDateRange(@Param("employeeId") UUID employeeId,
                                                             @Param("containerType") String containerType,
                                                             @Param("startDate") LocalDate startDate,
                                                             @Param("endDate") LocalDate endDate);
}
