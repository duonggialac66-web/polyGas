package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.PurchaseOrderSupplierResponse;

import java.util.List;
import java.util.UUID;

@Repository
public interface PurchaseOrderSupplierResponseRepository extends JpaRepository<PurchaseOrderSupplierResponse, UUID> {

    List<PurchaseOrderSupplierResponse> findByPurchaseOrderIdOrderByCreatedAtDesc(UUID purchaseOrderId);
}
