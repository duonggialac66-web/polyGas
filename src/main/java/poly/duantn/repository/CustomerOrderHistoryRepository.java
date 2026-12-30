package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerOrderHistory;

import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerOrderHistoryRepository extends JpaRepository<CustomerOrderHistory, UUID> {

    List<CustomerOrderHistory> findByCustomerOrderIdOrderByOccurredAtDesc(UUID customerOrderId);
}
