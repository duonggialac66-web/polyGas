package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierPriceHistory;

import java.util.List;
import java.util.UUID;

@Repository
public interface SupplierPriceHistoryRepository extends JpaRepository<SupplierPriceHistory, UUID> {

    List<SupplierPriceHistory> findBySupplierIdOrderByCreatedAtDesc(UUID supplierId);

    List<SupplierPriceHistory> findBySupplierIdAndInventoryIdOrderByCreatedAtDesc(UUID supplierId, UUID inventoryId);
}
