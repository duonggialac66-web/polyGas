package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.SupplierInvoiceStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierInvoiceRepository extends JpaRepository<SupplierInvoice, UUID> {

    Optional<SupplierInvoice> findBySupplierIdAndInvoiceNumber(UUID supplierId, String invoiceNumber);

    boolean existsBySupplierIdAndInvoiceNumber(UUID supplierId, String invoiceNumber);

    List<SupplierInvoice> findByStatus(SupplierInvoiceStatus status);

    List<SupplierInvoice> findBySupplierIdAndStatus(UUID supplierId, SupplierInvoiceStatus status);

    List<SupplierInvoice> findByGoodsReceiptId(UUID goodsReceiptId);

    Optional<SupplierInvoice> findFirstByEmptyShellPurchaseIdOrderByCreatedAtDesc(UUID emptyShellPurchaseId);

    List<SupplierInvoice> findByEmptyShellPurchaseIdIn(java.util.Collection<UUID> emptyShellPurchaseIds);

    List<SupplierInvoice> findByGoodsReceiptIdInAndEmptyShellPurchaseIsNotNull(java.util.Collection<UUID> goodsReceiptIds);
}
