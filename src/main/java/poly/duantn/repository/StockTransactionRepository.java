package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.StockTransaction;

import java.util.List;
import java.util.UUID;

@Repository
public interface StockTransactionRepository extends JpaRepository<StockTransaction, UUID> {

    /**
     * Lịch sử biến động của một loại bình, kèm sẵn người thực hiện để tránh N+1 khi hiển thị
     */
    @EntityGraph(attributePaths = {"inventory", "performedBy"})
    List<StockTransaction> findByInventoryIdOrderByCreatedAtDesc(UUID inventoryId);

    /**
     * Toàn bộ nhật ký kho (dùng cho màn hình tra cứu, số dòng thực tế còn nhỏ)
     */
    @EntityGraph(attributePaths = {"inventory", "performedBy"})
    List<StockTransaction> findAllByOrderByCreatedAtDesc();

    /**
     * Kiểm tra loại bình đã phát sinh nhật ký biến động kho chưa
     */
    boolean existsByInventoryId(UUID inventoryId);
}
