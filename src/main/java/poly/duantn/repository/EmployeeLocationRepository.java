package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.EmployeeLocation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository quản lý vị trí GPS trực tiếp của nhân viên giao hàng
 */
@Repository
public interface EmployeeLocationRepository extends JpaRepository<EmployeeLocation, UUID> {

    /**
     * Tìm bản ghi vị trí hiện tại theo ID nhân viên
     */
    @EntityGraph(attributePaths = {"employee"})
    Optional<EmployeeLocation> findByEmployeeId(UUID employeeId);

    /**
     * Lấy toàn bộ vị trí nhân viên mới cập nhật nhất (JOIN FETCH employee tránh LazyInitializationException)
     */
    @EntityGraph(attributePaths = {"employee"})
    List<EmployeeLocation> findAllByOrderByUpdatedAtDesc();

    /**
     * Lọc vị trí nhân viên theo trạng thái sẵn sàng (ONLINE / BUSY / OFFLINE)
     */
    @EntityGraph(attributePaths = {"employee"})
    List<EmployeeLocation> findByAvailabilityStatusOrderByUpdatedAtDesc(String availabilityStatus);
}
