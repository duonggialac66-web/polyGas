package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.PublicCatalogItemResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerPriceEntity;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerPriceRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.PublicCatalogService;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PublicCatalogServiceImpl implements PublicCatalogService {

    private final InventoryRepository inventoryRepository;
    private final CustomerRepository customerRepository;
    private final CustomerPriceRepository customerPriceRepository;

    @Override
    public List<PublicCatalogItemResponse> getPublicCatalog(String keyword, String authenticatedUsername) {
        Map<UUID, Double> customPriceMap = resolveCustomerPrices(authenticatedUsername);
        List<Inventory> inventories = inventoryRepository.findAll();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase();
            inventories = inventories.stream()
                    .filter(inv -> (inv.getContainerType() != null && inv.getContainerType().toLowerCase().contains(kw))
                            || (inv.getDescription() != null && inv.getDescription().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        return inventories.stream()
                .map(inv -> PublicCatalogItemResponse.fromEntity(inv, customPriceMap.get(inv.getId())))
                .collect(Collectors.toList());
    }

    @Override
    public PublicCatalogItemResponse getCatalogItem(UUID id, String authenticatedUsername) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm bình gas", "id", id));

        Map<UUID, Double> customPriceMap = resolveCustomerPrices(authenticatedUsername);
        return PublicCatalogItemResponse.fromEntity(inventory, customPriceMap.get(inventory.getId()));
    }

    private Map<UUID, Double> resolveCustomerPrices(String authenticatedUsername) {
        if (authenticatedUsername == null || authenticatedUsername.isBlank()) {
            return Collections.emptyMap();
        }
        Optional<Customer> customerOpt = customerRepository.findByUserUsername(authenticatedUsername);
        if (customerOpt.isEmpty()) {
            return Collections.emptyMap();
        }
        return customerPriceRepository.findByCustomerId(customerOpt.get().getId()).stream()
                .collect(Collectors.toMap(
                        cp -> cp.getInventory().getId(),
                        CustomerPriceEntity::getCurrentPrice,
                        (a, b) -> a
                ));
    }
}
