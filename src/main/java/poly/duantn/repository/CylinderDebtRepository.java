package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CylinderDebt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CylinderDebtRepository extends JpaRepository<CylinderDebt, UUID> {

    Optional<CylinderDebt> findByCustomerIdAndCylinderType(UUID customerId, String cylinderType);

    List<CylinderDebt> findByCustomerId(UUID customerId);

    List<CylinderDebt> findAllByOrderByLastUpdatedDesc();
}
