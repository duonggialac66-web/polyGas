package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.PublicCatalogItemResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.PublicCatalogService;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PublicCatalogServiceImpl implements PublicCatalogService {

    private final InventoryRepository inventoryRepository;

    @Override
    public List<PublicCatalogItemResponse> getPublicCatalog(String keyword) {
        List<Inventory> inventories = inventoryRepository.findAll();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase();
            inventories = inventories.stream()
                    .filter(inv -> (inv.getContainerType() != null && inv.getContainerType().toLowerCase().contains(kw))
                            || (inv.getDescription() != null && inv.getDescription().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        return inventories.stream()
                .map(PublicCatalogItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public PublicCatalogItemResponse getCatalogItem(UUID id) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm bình gas", "id", id));

        return PublicCatalogItemResponse.fromEntity(inventory);
    }
}
