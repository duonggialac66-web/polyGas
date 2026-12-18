package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.EmptyShellPurchase;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface EmptyShellPurchaseRepository extends JpaRepository<EmptyShellPurchase, UUID> {

    boolean existsByCode(String code);

    List<EmptyShellPurchase> findAllByOrderByCreatedAtDesc();

    List<EmptyShellPurchase> findByPurchaseDateBetweenOrderByCreatedAtDesc(LocalDate fromDate, LocalDate toDate);

    List<EmptyShellPurchase> findBySupplierIdOrderByCreatedAtDesc(UUID supplierId);
}
