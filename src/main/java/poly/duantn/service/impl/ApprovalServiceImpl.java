package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.ApprovalRequestResponse;
import poly.duantn.entity.ApprovalPolicy;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.ApprovalPolicyRepository;
import poly.duantn.repository.ApprovalRequestRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.ApprovalService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalPolicyRepository approvalPolicyRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public boolean checkAndRequest(ApprovalType type, String entityType, UUID entityId,
                                    Double amount, String reason, String username) {
        ApprovalPolicy policy = approvalPolicyRepository.findByApprovalType(type).orElse(null);
        if (policy == null || !policy.isRequireApproval()) {
            return false; // Không bật chính sách phê duyệt cho loại này
        }

        double threshold = policy.getThresholdAmount() != null ? policy.getThresholdAmount() : 0.0;
        double currentAmount = amount != null ? amount : 0.0;

        if (currentAmount <= threshold) {
            return false; // Dưới hoặc bằng ngưỡng, không cần phê duyệt
        }

        // Đã có yêu cầu được duyệt cho đúng đối tượng với hạn mức >= tổng tiền hiện tại → cho phép thực thi.
        // Nếu báo giá NCC làm tổng tiền tăng vượt mức đã duyệt trước đó thì buộc phải duyệt lại.
        if (entityId != null) {
            Optional<ApprovalRequest> approvedOpt = approvalRequestRepository
                    .findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                            entityType, entityId, type, ApprovalStatus.APPROVED);
            if (approvedOpt.isPresent()) {
                Double approvedAmount = approvedOpt.get().getAmount();
                if (approvedAmount == null || currentAmount <= approvedAmount + 0.01) {
                    return false;
                }
                log.info("Số tiền {} {} đã tăng vượt mức duyệt cũ ({} > {}), yêu cầu phê duyệt lại.",
                        entityType, entityId, currentAmount, approvedAmount);
            }
        }

        // Đang có yêu cầu chờ duyệt → cập nhật số tiền nếu thay đổi, vẫn chặn thực thi.
        if (entityId != null) {
            Optional<ApprovalRequest> pendingOpt = approvalRequestRepository
                    .findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                            entityType, entityId, type, ApprovalStatus.PENDING);
            if (pendingOpt.isPresent()) {
                ApprovalRequest pendingReq = pendingOpt.get();
                if (pendingReq.getAmount() != null && Math.abs(pendingReq.getAmount() - currentAmount) > 0.01) {
                    pendingReq.setAmount(currentAmount);
                    if (reason != null && !reason.isBlank()) {
                        pendingReq.setRequestReason(reason);
                    }
                    approvalRequestRepository.save(pendingReq);
                }
                return true;
            }
        }

        User requester = userRepository.findByUsername(username).orElse(null);
        if (requester == null) {
            throw new BadRequestException("Không tìm thấy thông tin người yêu cầu");
        }

        ApprovalRequest request = ApprovalRequest.builder()
                .approvalType(type)
                .entityType(entityType)
                .entityId(entityId)
                .amount(currentAmount)
                .status(ApprovalStatus.PENDING)
                .requester(requester)
                .requestReason(reason != null ? reason : "Vượt ngưỡng cấu hình (" + threshold + ")")
                .requestedAt(LocalDateTime.now())
                .build();

        approvalRequestRepository.save(request);
        log.warn("Nghiệp vụ {} vượt ngưỡng ({} > {}), đã tạo yêu cầu phê duyệt PENDING ID={}",
                type, currentAmount, threshold, request.getId());
        return true;
    }

    @Override
    @Transactional
    public ApprovalRequestResponse approve(UUID requestId, String comment, String username) {
        ApprovalRequest request = approvalRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phê duyệt", "id", requestId));

        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể duyệt yêu cầu đang ở trạng thái Chờ duyệt");
        }

        User approver = userRepository.findByUsername(username).orElse(null);
        if (approver == null) {
            throw new BadRequestException("Không tìm thấy thông tin người phê duyệt");
        }

        request.setStatus(ApprovalStatus.APPROVED);
        request.setApprover(approver);
        request.setApprovalComment(comment);
        request.setResolvedAt(LocalDateTime.now());

        ApprovalRequest saved = approvalRequestRepository.save(request);
        log.info("Đã phê duyệt yêu cầu {} bởi {}", saved.getId(), approver.getName());
        return ApprovalRequestResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ApprovalRequestResponse reject(UUID requestId, String comment, String username) {
        ApprovalRequest request = approvalRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Yêu cầu phê duyệt", "id", requestId));

        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể từ chối yêu cầu đang ở trạng thái Chờ duyệt");
        }

        User approver = userRepository.findByUsername(username).orElse(null);
        if (approver == null) {
            throw new BadRequestException("Không tìm thấy thông tin người phê duyệt");
        }

        request.setStatus(ApprovalStatus.REJECTED);
        request.setApprover(approver);
        request.setApprovalComment(comment);
        request.setResolvedAt(LocalDateTime.now());

        ApprovalRequest saved = approvalRequestRepository.save(request);
        log.info("Đã từ chối yêu cầu {} bởi {}", saved.getId(), approver.getName());
        return ApprovalRequestResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalRequestResponse> search(ApprovalStatus status, ApprovalType type) {
        List<ApprovalRequest> list;
        if (status != null && type != null) {
            list = approvalRequestRepository.findByApprovalTypeAndStatus(type, status);
        } else if (status != null) {
            list = approvalRequestRepository.findByStatusOrderByRequestedAtDesc(status);
        } else {
            list = approvalRequestRepository.findAll();
        }
        return list.stream().map(ApprovalRequestResponse::fromEntity).collect(Collectors.toList());
    }
}
