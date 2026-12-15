package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierInvoiceItem;

import java.util.List;
import java.util.UUID;

@Repository
public interface SupplierInvoiceItemRepository extends JpaRepository<SupplierInvoiceItem, UUID> {

    List<SupplierInvoiceItem> findBySupplierInvoiceId(UUID invoiceId);
}
