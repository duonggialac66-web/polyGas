package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Stocktake;
import poly.duantn.entity.enums.StocktakeStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StocktakeRepository extends JpaRepository<Stocktake, UUID> {

    Optional<Stocktake> findByStocktakeCode(String stocktakeCode);

    boolean existsByStocktakeCode(String stocktakeCode);

    @EntityGraph(attributePaths = {"createdBy", "items", "items.inventory"})
    List<Stocktake> findAllByOrderByStocktakeDateDescCreatedAtDesc();

    @EntityGraph(attributePaths = {"createdBy", "items", "items.inventory"})
    List<Stocktake> findByStatusOrderByStocktakeDateDescCreatedAtDesc(StocktakeStatus status);

    @EntityGraph(attributePaths = {"createdBy", "items", "items.inventory"})
    List<Stocktake> findByStocktakeDateBetweenOrderByStocktakeDateDescCreatedAtDesc(LocalDate fromDate, LocalDate toDate);

    @EntityGraph(attributePaths = {"createdBy", "items", "items.inventory"})
    @Query("SELECT s FROM Stocktake s WHERE s.id = :id")
    Optional<Stocktake> findByIdWithDetails(@Param("id") UUID id);
}
