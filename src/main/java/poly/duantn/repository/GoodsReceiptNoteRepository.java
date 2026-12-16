package poly.duantn.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.enums.GoodsReceiptStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Phase 2 - P2-1: Repository cho Phiếu nhận hàng (GRN)
 */
@Repository
public interface GoodsReceiptNoteRepository extends JpaRepository<GoodsReceiptNote, UUID> {

    /**
     * Khóa bi quan dòng GRN khi xác nhận để tránh cộng tồn/ghi vỏ 2 lần khi request đồng thời.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM GoodsReceiptNote g WHERE g.id = :id")
    Optional<GoodsReceiptNote> findByIdForUpdate(@Param("id") UUID id);

    /**
     * Tìm phiếu nhận hàng theo mã phiếu
     */
    Optional<GoodsReceiptNote> findByReceiptCode(String receiptCode);

    /**
     * Kiểm tra mã phiếu đã tồn tại
     */
    boolean existsByReceiptCode(String receiptCode);

    /**
     * Lấy danh sách phiếu nhận hàng theo đơn đặt hàng
     */
    @Query("SELECT g FROM GoodsReceiptNote g WHERE g.purchaseOrder.id = :poId ORDER BY g.createdAt DESC")
    List<GoodsReceiptNote> findByPurchaseOrderId(@Param("poId") UUID poId);

    /**
     * Lấy danh sách phiếu nhận hàng theo nhà cung cấp
     */
    @Query("SELECT g FROM GoodsReceiptNote g WHERE g.supplier.id = :supplierId ORDER BY g.createdAt DESC")
    List<GoodsReceiptNote> findBySupplierId(@Param("supplierId") UUID supplierId);

    /**
     * Lấy danh sách phiếu theo trạng thái
     */
    List<GoodsReceiptNote> findByStatus(GoodsReceiptStatus status);

    /**
     * Lấy danh sách phiếu trong khoảng thời gian
     */
    @Query("SELECT g FROM GoodsReceiptNote g WHERE g.receivedAt BETWEEN :fromDate AND :toDate ORDER BY g.receivedAt DESC")
    List<GoodsReceiptNote> findByReceivedAtBetween(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /**
     * Đếm số phiếu chưa xác nhận (DRAFT, COUNTING, INSPECTED)
     */
    @Query("SELECT COUNT(g) FROM GoodsReceiptNote g WHERE g.status IN ('DRAFT', 'COUNTING', 'INSPECTED')")
    long countPendingReceipts();

    /**
     * Lấy phiếu nhận hàng mới nhất của đơn đặt hàng
     */
    @Query("SELECT g FROM GoodsReceiptNote g WHERE g.purchaseOrder.id = :poId ORDER BY g.createdAt DESC")
    Optional<GoodsReceiptNote> findLatestByPurchaseOrderId(@Param("poId") UUID poId);
}
