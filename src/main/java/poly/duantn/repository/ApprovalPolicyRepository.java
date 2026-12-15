package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.ApprovalPolicy;
import poly.duantn.entity.enums.ApprovalType;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApprovalPolicyRepository extends JpaRepository<ApprovalPolicy, UUID> {
    Optional<ApprovalPolicy> findByApprovalType(ApprovalType approvalType);
}
