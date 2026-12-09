package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierCylinderTransaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierCylinderTransactionRepository extends JpaRepository<SupplierCylinderTransaction, UUID> {

    /**
     * Lịch sử giao dịch vỏ của một nhà cung cấp, mới nhất trước
     */
    List<SupplierCylinderTransaction> findBySupplierIdOrderByCreatedAtDesc(UUID supplierId);

    /**
     * Giao dịch vỏ gần nhất của một nhà cung cấp
     */
    Optional<SupplierCylinderTransaction> findFirstBySupplierIdOrderByCreatedAtDesc(UUID supplierId);

    long countBySupplierId(UUID supplierId);

    /**
     * Kiểm tra đã có giao dịch nợ vỏ cho đơn nhập hàng chưa
     */
    boolean existsByPurchaseOrderIdAndTransactionType(UUID purchaseOrderId, poly.duantn.entity.enums.SupplierCylinderTransactionType transactionType);
}
