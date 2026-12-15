package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.enums.CylinderTransactionType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CylinderTransactionRepository extends JpaRepository<CylinderTransaction, UUID> {

    Optional<CylinderTransaction> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<CylinderTransaction> findByCustomerIdOrderByTransactionTimeDesc(UUID customerId);

    List<CylinderTransaction> findByCustomerIdAndTypeOrderByTransactionTimeDesc(
            UUID customerId, CylinderTransactionType type);

    List<CylinderTransaction> findByCustomerIdAndCylinderType(UUID customerId, String cylinderType);

    List<CylinderTransaction> findByCustomerOrderId(UUID customerOrderId);
}
