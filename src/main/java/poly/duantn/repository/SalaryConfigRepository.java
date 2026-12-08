package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.SalaryConfig;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalaryConfigRepository extends JpaRepository<SalaryConfig, UUID> {

    @EntityGraph(attributePaths = {"inventory"})
    List<SalaryConfig> findAllByOrderByInventoryContainerTypeAsc();

    /**
     * Tìm cấu hình hoa hồng theo khóa ngoại inventory_id
     */
    @EntityGraph(attributePaths = {"inventory"})
    Optional<SalaryConfig> findByInventoryId(UUID inventoryId);

    /**
     * Tìm cấu hình hoa hồng theo tên loại bình thông qua khóa ngoại liên kết
     */
    Optional<SalaryConfig> findByInventoryContainerType(String containerType);

    /**
     * Kiểm tra loại bình đã có cấu hình hoa hồng chưa
     */
    boolean existsByInventoryId(UUID inventoryId);
}
