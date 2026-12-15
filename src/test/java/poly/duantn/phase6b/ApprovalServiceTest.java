package poly.duantn.phase6b;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import poly.duantn.entity.ApprovalPolicy;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.ApprovalPolicyRepository;
import poly.duantn.repository.ApprovalRequestRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.ApprovalServiceImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 6B - P6B-7: Kiểm thử ngưỡng phê duyệt (P6B-4).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApprovalServiceTest {

    @Mock private ApprovalPolicyRepository approvalPolicyRepository;
    @Mock private ApprovalRequestRepository approvalRequestRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private ApprovalServiceImpl service;

    private final User admin = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();

    @Test
    @DisplayName("TC-P6B-14: Không có chính sách → không cần duyệt")
    void noPolicyMeansNoApproval() {
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.empty());

        assertFalse(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                UUID.randomUUID(), 100_000_000.0, "lý do", "admin"));
        verify(approvalRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P6B-15: Dưới ngưỡng → không tạo yêu cầu")
    void belowThresholdNoRequest() {
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.of(policy(ApprovalType.PURCHASE_ORDER, 50_000_000.0)));

        assertFalse(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                UUID.randomUUID(), 10_000_000.0, "lý do", "admin"));
        verify(approvalRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P6B-16: Vượt ngưỡng → tạo yêu cầu PENDING")
    void aboveThresholdCreatesPendingRequest() {
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.of(policy(ApprovalType.PURCHASE_ORDER, 50_000_000.0)));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        UUID entityId = UUID.randomUUID();

        assertTrue(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                entityId, 80_000_000.0, "Đơn lớn", "admin"));

        ArgumentCaptor<ApprovalRequest> captor = ArgumentCaptor.forClass(ApprovalRequest.class);
        verify(approvalRequestRepository).save(captor.capture());
        ApprovalRequest saved = captor.getValue();
        assertEquals(ApprovalStatus.PENDING, saved.getStatus());
        assertEquals(ApprovalType.PURCHASE_ORDER, saved.getApprovalType());
        assertEquals(entityId, saved.getEntityId());
        assertEquals(80_000_000.0, saved.getAmount());
        assertEquals(admin, saved.getRequester());
    }

    @Test
    @DisplayName("TC-P6B-17: Chính sách tắt yêu cầu duyệt thì bỏ qua ngưỡng")
    void disabledPolicySkips() {
        ApprovalPolicy policy = policy(ApprovalType.PURCHASE_ORDER, 0.0);
        policy.setRequireApproval(false);
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.of(policy));

        assertFalse(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                UUID.randomUUID(), 999_999_999.0, "lý do", "admin"));
    }

    @Test
    @DisplayName("TC-P6B-18: Duyệt yêu cầu PENDING chuyển APPROVED")
    void approvePendingRequest() {
        ApprovalRequest request = ApprovalRequest.builder()
                .id(UUID.randomUUID())
                .approvalType(ApprovalType.PURCHASE_ORDER)
                .status(ApprovalStatus.PENDING)
                .build();
        when(approvalRequestRepository.findById(request.getId())).thenReturn(Optional.of(request));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(approvalRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.approve(request.getId(), "Đồng ý", "admin");

        assertEquals(ApprovalStatus.APPROVED, response.getStatus());
        assertEquals(admin.getId(), response.getApproverId());
        assertNotNull(response.getResolvedAt());
    }

    @Test
    @DisplayName("TC-P6B-19: Không thể duyệt lại yêu cầu đã xử lý")
    void cannotApproveProcessedRequest() {
        ApprovalRequest request = ApprovalRequest.builder()
                .id(UUID.randomUUID())
                .status(ApprovalStatus.APPROVED)
                .build();
        when(approvalRequestRepository.findById(request.getId())).thenReturn(Optional.of(request));

        assertThrows(BadRequestException.class,
                () -> service.approve(request.getId(), "ok", "admin"));
    }

    @Test
    @DisplayName("TC-P6B-20: Từ chối yêu cầu PENDING chuyển REJECTED")
    void rejectPendingRequest() {
        ApprovalRequest request = ApprovalRequest.builder()
                .id(UUID.randomUUID())
                .status(ApprovalStatus.PENDING)
                .build();
        when(approvalRequestRepository.findById(request.getId())).thenReturn(Optional.of(request));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(approvalRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.reject(request.getId(), "Không hợp lý", "admin");

        assertEquals(ApprovalStatus.REJECTED, response.getStatus());
        assertEquals("Không hợp lý", response.getApprovalComment());
    }

    @Test
    @DisplayName("TC-P6B-21: Tìm kiếm theo trạng thái và loại")
    void searchByStatusAndType() {
        when(approvalRequestRepository.findByApprovalTypeAndStatus(
                ApprovalType.PURCHASE_ORDER, ApprovalStatus.PENDING))
                .thenReturn(List.of(ApprovalRequest.builder()
                        .approvalType(ApprovalType.PURCHASE_ORDER)
                        .status(ApprovalStatus.PENDING)
                        .build()));

        var result = service.search(ApprovalStatus.PENDING, ApprovalType.PURCHASE_ORDER);
        assertEquals(1, result.size());
        assertEquals(ApprovalStatus.PENDING, result.get(0).getStatus());
    }

    @Test
    @DisplayName("TC-P6B-36: Đã có yêu cầu APPROVED → cho phép thực thi, không tạo trùng")
    void approvedRequestAllowsExecution() {
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.of(policy(ApprovalType.PURCHASE_ORDER, 50_000_000.0)));
        UUID entityId = UUID.randomUUID();
        when(approvalRequestRepository
                .findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                        "PurchaseOrder", entityId, ApprovalType.PURCHASE_ORDER, ApprovalStatus.APPROVED))
                .thenReturn(Optional.of(ApprovalRequest.builder()
                        .status(ApprovalStatus.APPROVED).build()));

        assertFalse(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                entityId, 80_000_000.0, "duyệt lại", "admin"));
        verify(approvalRequestRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P6B-37: Đang có yêu cầu PENDING → chặn, không tạo yêu cầu trùng")
    void pendingRequestBlocksWithoutDuplicate() {
        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER))
                .thenReturn(Optional.of(policy(ApprovalType.PURCHASE_ORDER, 50_000_000.0)));
        UUID entityId = UUID.randomUUID();
        when(approvalRequestRepository
                .findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                        "PurchaseOrder", entityId, ApprovalType.PURCHASE_ORDER, ApprovalStatus.PENDING))
                .thenReturn(Optional.of(ApprovalRequest.builder()
                        .status(ApprovalStatus.PENDING).build()));

        assertTrue(service.checkAndRequest(ApprovalType.PURCHASE_ORDER, "PurchaseOrder",
                entityId, 80_000_000.0, "gửi lại", "admin"));
        verify(approvalRequestRepository, never()).save(any());
    }

    private ApprovalPolicy policy(ApprovalType type, double threshold) {
        return ApprovalPolicy.builder()
                .approvalType(type)
                .policyName("Chính sách")
                .thresholdAmount(threshold)
                .requireApproval(true)
                .build();
    }
}
