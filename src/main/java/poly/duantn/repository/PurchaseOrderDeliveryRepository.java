package poly.duantn.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.PurchaseOrderDelivery;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PurchaseOrderDeliveryRepository extends JpaRepository<PurchaseOrderDelivery, UUID> {

    /**
     * Khóa bi quan đợt giao khi tạo GRN để tránh 2 phiếu nhận cùng một đợt.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM PurchaseOrderDelivery d WHERE d.id = :id")
    Optional<PurchaseOrderDelivery> findByIdForUpdate(@Param("id") UUID id);

    List<PurchaseOrderDelivery> findByPurchaseOrderIdOrderByBatchNoAsc(UUID purchaseOrderId);
}
