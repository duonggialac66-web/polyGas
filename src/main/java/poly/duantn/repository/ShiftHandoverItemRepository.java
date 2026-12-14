package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.ShiftHandoverItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShiftHandoverItemRepository extends JpaRepository<ShiftHandoverItem, UUID> {

    List<ShiftHandoverItem> findByDeliveryShiftId(UUID deliveryShiftId);

    Optional<ShiftHandoverItem> findByDeliveryShiftIdAndInventoryId(UUID deliveryShiftId, UUID inventoryId);

    void deleteByDeliveryShiftId(UUID deliveryShiftId);
}
