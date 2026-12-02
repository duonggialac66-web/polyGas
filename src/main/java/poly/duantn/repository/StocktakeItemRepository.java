package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.StocktakeItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StocktakeItemRepository extends JpaRepository<StocktakeItem, UUID> {

    List<StocktakeItem> findByStocktakeId(UUID stocktakeId);

    Optional<StocktakeItem> findByStocktakeIdAndInventoryId(UUID stocktakeId, UUID inventoryId);

    void deleteByStocktakeId(UUID stocktakeId);
}
