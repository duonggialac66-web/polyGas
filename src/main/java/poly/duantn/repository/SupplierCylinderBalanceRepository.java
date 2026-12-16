package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SupplierCylinderBalance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierCylinderBalanceRepository extends JpaRepository<SupplierCylinderBalance, UUID> {

    Optional<SupplierCylinderBalance> findBySupplierIdAndContainerType(UUID supplierId, String containerType);

    List<SupplierCylinderBalance> findBySupplierIdOrderByContainerTypeAsc(UUID supplierId);
}
