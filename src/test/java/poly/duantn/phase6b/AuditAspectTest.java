package poly.duantn.phase6b;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import poly.duantn.aspect.Audit;
import poly.duantn.aspect.AuditAspect;
import poly.duantn.entity.User;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuditLogService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 6B - P6B-7: Kiểm thử audit aspect (P6B-3).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditAspectTest {

    @Mock private AuditLogService auditLogService;
    @Mock private UserRepository userRepository;

    @InjectMocks private AuditAspect aspect;

    private UUID actorId;

    @BeforeEach
    void setUp() {
        actorId = UUID.randomUUID();
        when(userRepository.findByUsername("admin01"))
                .thenReturn(Optional.of(User.builder().id(actorId).username("admin01").build()));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin01", "n/a",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /** Đối tượng giả lập nghiệp vụ có method gắn @Audit. */
    static class FakeService {
        @Audit(action = "PO_SUBMIT", entity = "PurchaseOrder")
        public String submit(UUID id, String note) {
            return "OK";
        }

        @Audit(action = "PO_APPROVE", entity = "PurchaseOrder")
        public String fail(UUID id) {
            throw new IllegalStateException("không hợp lệ");
        }

        @Audit(action = "CYLINDER_TRANSACTION_RECORD", entity = "CylinderTransaction")
        public String deny(UUID id) {
            throw new AccessDeniedException("Thiếu quyền CYLINDER_MOVEMENT_RECORD");
        }
    }

    private FakeService proxy() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new FakeService());
        factory.addAspect(aspect);
        return factory.getProxy();
    }

    @Test
    @DisplayName("TC-P6B-12: Thao tác nhạy cảm thành công sinh bản ghi audit")
    void successfulActionIsAudited() {
        UUID entityId = UUID.randomUUID();

        assertEquals("OK", proxy().submit(entityId, "ghi chú"));

        verify(auditLogService).recordForActor(eq(actorId), eq("PO_SUBMIT"), eq("PurchaseOrder"),
                eq(entityId), any(), anyString(), isNull(), eq("API"));
    }

    @Test
    @DisplayName("TC-P6B-13: Thao tác lỗi vẫn ghi audit và ném lại exception")
    void failedActionIsAuditedAndRethrown() {
        UUID entityId = UUID.randomUUID();

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> proxy().fail(entityId));
        assertTrue(ex.getMessage().contains("không hợp lệ"));

        verify(auditLogService).recordForActor(eq(actorId), eq("PO_APPROVE"), eq("PurchaseOrder"),
                eq(entityId), any(), isNull(), contains("IllegalStateException"), eq("API"));
    }

    @Test
    @DisplayName("Thao tác bị từ chối quyền (AccessDeniedException) không ghi bản ghi audit")
    void accessDeniedActionIsNotAudited() {
        UUID entityId = UUID.randomUUID();

        assertThrows(AccessDeniedException.class, () -> proxy().deny(entityId));

        verify(auditLogService, never()).recordForActor(any(), anyString(), anyString(),
                any(), any(), any(), any(), any());
    }
}
