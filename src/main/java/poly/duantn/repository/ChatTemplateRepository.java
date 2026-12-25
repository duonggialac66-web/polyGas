package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import poly.duantn.entity.ChatTemplate;

import java.util.List;
import java.util.UUID;

public interface ChatTemplateRepository extends JpaRepository<ChatTemplate, UUID> {

    List<ChatTemplate> findByActiveTrueOrderByDisplayOrderAscTitleAsc();

    List<ChatTemplate> findAllByOrderByDisplayOrderAscTitleAsc();
}
