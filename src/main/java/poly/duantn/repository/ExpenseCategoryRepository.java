package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.ExpenseCategory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    Optional<ExpenseCategory> findByNormalizedName(String normalizedName);

    boolean existsByNormalizedName(String normalizedName);

    List<ExpenseCategory> findAllByOrderByNameAsc();
}
