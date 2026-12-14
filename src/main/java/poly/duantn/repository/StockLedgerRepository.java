package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.StockLedgerEntry;

import java.util.List;
import java.util.UUID;

@Repository
public interface StockLedgerRepository extends JpaRepository<StockLedgerEntry, UUID> {

    List<StockLedgerEntry> findByReferenceCodeOrderByCreatedAtAsc(String referenceCode);

    List<StockLedgerEntry> findAllByOrderByCreatedAtDesc();
}
