package poly.duantn.phase6a;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.RoleDefinitionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.repository.UserRoleRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Kiểm thử query đếm và lọc OWNER còn hiệu lực trong {@link UserRoleRepository}.
 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:polygas_ur_test;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class UserRoleRepositoryTest {

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private RoleDefinitionRepository roleDefinitionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("countActiveByRoleId và findActiveUserIdsByRoleCode không đếm user INACTIVE, UserRole hết hạn validTo hoặc đã bị thu hồi")
    void countActiveByRoleIdExcludesInactiveExpiredAndRevoked() {
        RoleDefinition ownerRole = roleDefinitionRepository.save(RoleDefinition.builder()
                .code("OWNER")
                .name("Chủ cửa hàng")
                .systemRole(true)
                .protectedRole(true)
                .active(true)
                .build());

        LocalDateTime now = LocalDateTime.now();

        User activeOwner = userRepository.save(User.builder()
                .name("Active Owner")
                .username("active_owner")
                .password("encoded")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        User inactiveOwner = userRepository.save(User.builder()
                .name("Inactive Owner")
                .username("inactive_owner")
                .password("encoded")
                .role(Role.ADMIN)
                .status(UserStatus.INACTIVE)
                .build());

        User expiredOwner = userRepository.save(User.builder()
                .name("Expired Owner")
                .username("expired_owner")
                .password("encoded")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        User revokedOwner = userRepository.save(User.builder()
                .name("Revoked Owner")
                .username("revoked_owner")
                .password("encoded")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        // 1. Hợp lệ: user ACTIVE, trong khoảng hiệu lực, chưa thu hồi -> ĐƯỢC ĐẾM
        userRoleRepository.save(UserRole.builder()
                .user(activeOwner)
                .role(ownerRole)
                .validFrom(now.minusDays(1))
                .validTo(null)
                .build());

        // 2. User bị khóa INACTIVE -> KHÔNG ĐƯỢC ĐẾM
        userRoleRepository.save(UserRole.builder()
                .user(inactiveOwner)
                .role(ownerRole)
                .validFrom(now.minusDays(1))
                .validTo(null)
                .build());

        // 3. Hết hạn validTo -> KHÔNG ĐƯỢC ĐẾM
        userRoleRepository.save(UserRole.builder()
                .user(expiredOwner)
                .role(ownerRole)
                .validFrom(now.minusDays(5))
                .validTo(now.minusMinutes(5))
                .build());

        // 4. Đã thu hồi revokedAt -> KHÔNG ĐƯỢC ĐẾM
        userRoleRepository.save(UserRole.builder()
                .user(revokedOwner)
                .role(ownerRole)
                .validFrom(now.minusDays(5))
                .revokedAt(now.minusMinutes(1))
                .build());

        long activeCount = userRoleRepository.countActiveByRoleId(ownerRole.getId());
        assertEquals(1L, activeCount);

        List<UUID> activeOwnerIds = userRoleRepository.findActiveUserIdsByRoleCode("OWNER", now);
        assertEquals(List.of(activeOwner.getId()), activeOwnerIds);
    }
}
