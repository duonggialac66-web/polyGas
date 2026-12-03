package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.DocumentChangeLog;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentChangeLogRepository extends JpaRepository<DocumentChangeLog, UUID> {

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentChangeLog> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentChangeLog> findByDocumentTypeOrderByCreatedAtDesc(String documentType);

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentChangeLog> findByDocumentIdOrderByCreatedAtDesc(UUID documentId);

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentChangeLog> findByDocumentTypeAndDocumentIdOrderByCreatedAtDesc(String documentType, UUID documentId);

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentChangeLog> findByPerformedByIdOrderByCreatedAtDesc(UUID performedById);
}
