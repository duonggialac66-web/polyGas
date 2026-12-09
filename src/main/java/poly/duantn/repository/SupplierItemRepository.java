package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierItemRepository extends JpaRepository<SupplierItem, UUID> {

    List<SupplierItem> findByInventoryId(UUID inventoryId);

    List<SupplierItem> findBySupplierId(UUID supplierId);

    boolean existsByInventoryId(UUID inventoryId);

    boolean existsBySupplierIdAndInventoryId(UUID supplierId, UUID inventoryId);

    Optional<SupplierItem> findBySupplierIdAndInventoryId(UUID supplierId, UUID inventoryId);

    List<SupplierItem> findByInventoryIdAndIsActiveTrue(UUID inventoryId);

    List<SupplierItem> findBySupplierIdAndIsActiveTrue(UUID supplierId);
}
