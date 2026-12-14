package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.DeliveryShift;
import poly.duantn.entity.enums.DeliveryShiftStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeliveryShiftRepository extends JpaRepository<DeliveryShift, UUID> {

    boolean existsByCode(String code);

    Optional<DeliveryShift> findByCode(String code);

    List<DeliveryShift> findAllByOrderByCreatedAtDesc();

    List<DeliveryShift> findByShipperIdOrderByCreatedAtDesc(UUID shipperId);

    List<DeliveryShift> findByStatusOrderByCreatedAtDesc(DeliveryShiftStatus status);

    /**
     * Ca giao đang mở của shipper (chưa được admin duyệt) — mỗi shipper chỉ có tối đa 1 ca đang mở
     */
    Optional<DeliveryShift> findFirstByShipperIdAndStatusInOrderByCreatedAtDesc(UUID shipperId,
                                                                              Collection<DeliveryShiftStatus> statuses);

    List<DeliveryShift> findByShipperIdAndStatusInOrderByCreatedAtDesc(UUID shipperId,
                                                                     Collection<DeliveryShiftStatus> statuses);

    List<DeliveryShift> findByDeliveryDateBetweenOrderByCreatedAtDesc(LocalDate fromDate, LocalDate toDate);

    long countByShipperIdAndStatusIn(UUID shipperId, Collection<DeliveryShiftStatus> statuses);
}
