package poly.duantn.phase6b;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import poly.duantn.dto.AuditLogResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.AuditLog;
import poly.duantn.entity.User;
import poly.duantn.repository.AuditLogRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.AuditLogServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 6B - P6B-7: Kiểm thử nhật ký kiểm toán (P6B-2).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditLogServiceImplTest {

    @Mock private AuditLogRepository auditLogRepository;
    @Mock private ObjectMapper objectMapper;
    @Mock private UserRepository userRepository;

    @InjectMocks private AuditLogServiceImpl service;

    @Test
    @DisplayName("TC-P6B-08: Ghi audit lưu đủ before/after JSON")
    void recordStoresBeforeAfter() throws Exception {
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"status\":\"PENDING\"}");
        UUID entityId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        service.recordForActor(actorId, "PO_SUBMIT", "PurchaseOrder", entityId,
                Map.of("status", "DRAFT"), Map.of("status", "SUBMITTED"), "Gửi đơn", "API");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertEquals("PO_SUBMIT", saved.getActionCode());
        assertEquals("PurchaseOrder", saved.getEntityType());
        assertEquals(entityId, saved.getEntityId());
        assertEquals(actorId, saved.getActorUserId());
        assertEquals("{\"status\":\"PENDING\"}", saved.getBeforeJson());
        assertNotNull(saved.getOccurredAt());
    }

    @Test
    @DisplayName("TC-P6B-09: Lỗi serialize không làm hỏng nghiệp vụ chính")
    void serializationFailureIsSwallowed() throws Exception {
        when(objectMapper.writeValueAsString(any())).thenThrow(new RuntimeException("boom"));

        assertDoesNotThrow(() -> service.record("PO_SUBMIT", "PurchaseOrder",
                UUID.randomUUID(), new Object(), new Object(), null, "API"));

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertNull(captor.getValue().getBeforeJson());
        assertNull(captor.getValue().getAfterJson());
    }

    @Test
    @DisplayName("TC-P6B-10: Lỗi ghi DB không ném ra ngoài")
    void repositoryFailureIsSwallowed() throws Exception {
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(auditLogRepository.save(any())).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> service.record("GRN_CONFIRM", "GoodsReceiptNote",
                UUID.randomUUID(), null, null, null, "API"));
    }

    @Test
    @DisplayName("TC-P6B-11: Tìm kiếm audit truyền bộ lọc và sắp xếp mới nhất trước")
    void searchDelegatesToSpecification() {
        when(auditLogRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(AuditLog.builder().actionCode("PO_SUBMIT").build()));

        List<AuditLog> result = service.search("PO_SUBMIT", "PurchaseOrder",
                UUID.randomUUID(), LocalDateTime.now().minusDays(1), LocalDateTime.now());

        assertEquals(1, result.size());
        verify(auditLogRepository).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @DisplayName("TC-P6B-11B: Tra cứu phân trang giải mã tên người thực hiện và lọc theo từ khóa")
    void searchPagedResolvesActorAndPaginates() {
        UUID actorId = UUID.randomUUID();
        User actor = User.builder().id(actorId).username("accountant01").name("Trần Thị Hạnh").build();
        AuditLog entry = AuditLog.builder()
                .id(UUID.randomUUID())
                .actorUserId(actorId)
                .actionCode("ORDER_CREATE")
                .entityType("CustomerOrder")
                .occurredAt(LocalDateTime.now())
                .build();

        when(userRepository.findAll()).thenReturn(List.of(actor));
        when(userRepository.findAllById(anyCollection())).thenReturn(List.of(actor));
        Page<AuditLog> page = new PageImpl<>(List.of(entry));
        when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        PageResponse<AuditLogResponse> result = service.searchPaged(
                null, "Hạnh", "ORDER_CREATE", "CustomerOrder", null, null, null, 0, 20);

        assertEquals(1, result.getTotalElements());
        assertEquals("accountant01", result.getContent().get(0).getActorUsername());
        assertEquals("Trần Thị Hạnh", result.getContent().get(0).getActorName());
    }
}
