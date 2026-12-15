package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CustomerPortfolio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerPortfolioRepository extends JpaRepository<CustomerPortfolio, UUID> {

    @Query("""
            select (count(p) > 0) from CustomerPortfolio p
            where p.customer.id = :customerId
              and p.salesUser.id = :salesUserId
              and p.validFrom <= :now
              and (p.validTo is null or p.validTo >= :now)
              and p.revokedAt is null
            """)
    boolean existsActive(@Param("customerId") UUID customerId,
                         @Param("salesUserId") UUID salesUserId,
                         @Param("now") LocalDateTime now);

    @Query("""
            select distinct p.customer.id from CustomerPortfolio p
            where p.salesUser.id = :salesUserId
              and p.validFrom <= :now
              and (p.validTo is null or p.validTo >= :now)
              and p.revokedAt is null
            """)
    List<UUID> findActiveCustomerIdsBySalesUserId(@Param("salesUserId") UUID salesUserId,
                                                  @Param("now") LocalDateTime now);

    List<CustomerPortfolio> findByCustomerIdAndRevokedAtIsNull(UUID customerId);

    List<CustomerPortfolio> findBySalesUserIdAndRevokedAtIsNull(UUID salesUserId);
}
