package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierItemRepository extends JpaRepository<SupplierItem, UUID> {

    List<SupplierItem> findBySupplierId(UUID supplierId);

    List<SupplierItem> findBySupplierIdAndIsActiveTrue(UUID supplierId);

    boolean existsBySupplierIdAndGasTypeName(UUID supplierId, String gasTypeName);

    Optional<SupplierItem> findBySupplierIdAndGasTypeName(UUID supplierId, String gasTypeName);
}
