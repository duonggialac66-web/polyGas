package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.RoleDefinition;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoleDefinitionRepository extends JpaRepository<RoleDefinition, UUID> {

    Optional<RoleDefinition> findByCode(String code);

    boolean existsByCode(String code);

    List<RoleDefinition> findByActiveTrueOrderByCodeAsc();

    List<RoleDefinition> findByProtectedRoleTrue();
}
