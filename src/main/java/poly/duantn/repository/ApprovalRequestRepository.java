package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, UUID>,
        JpaSpecificationExecutor<ApprovalRequest> {

    List<ApprovalRequest> findByStatusOrderByRequestedAtDesc(ApprovalStatus status);

    List<ApprovalRequest> findByApprovalTypeAndStatus(ApprovalType approvalType, ApprovalStatus status);

    List<ApprovalRequest> findByRequesterIdOrderByRequestedAtDesc(UUID requesterId);

    Optional<ApprovalRequest> findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
            String entityType, UUID entityId, ApprovalType approvalType, ApprovalStatus status);
}
