package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CustomerPriceRequest;
import poly.duantn.dto.CustomerPriceResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerPriceEntity;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerPriceRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.CustomerPriceService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CustomerPriceServiceImpl implements CustomerPriceService {

    private final CustomerPriceRepository customerPriceRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public List<CustomerPriceResponse> getCustomerPrices(UUID customerId, UUID inventoryId) {
        List<CustomerPriceEntity> list;
        if (customerId != null && inventoryId != null) {
            list = customerPriceRepository.findByCustomerIdAndInventoryId(customerId, inventoryId)
                    .map(Collections::singletonList)
                    .orElse(Collections.emptyList());
        } else if (customerId != null) {
            list = customerPriceRepository.findByCustomerId(customerId);
        } else if (inventoryId != null) {
            list = customerPriceRepository.findByInventoryId(inventoryId);
        } else {
            list = customerPriceRepository.findAll();
        }
        return list.stream()
                .map(CustomerPriceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public CustomerPriceResponse getCustomerPriceById(UUID id) {
        CustomerPriceEntity entity = customerPriceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Giá riêng khách hàng", "id", id));
        return CustomerPriceResponse.fromEntity(entity);
    }

    @Override
    public CustomerPriceResponse resolvePrice(UUID customerId, UUID inventoryId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", customerId));
        Inventory inventory = inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", inventoryId));

        Optional<CustomerPriceEntity> customOpt = customerPriceRepository.findByCustomerIdAndInventoryId(customerId, inventoryId);
        if (customOpt.isPresent()) {
            return CustomerPriceResponse.fromEntity(customOpt.get());
        }

        return CustomerPriceResponse.builder()
                .id(null)
                .customerId(customer.getId())
                .customerName(customer.getName())
                .customerTier(customer.getCustomerTier())
                .inventoryId(inventory.getId())
                .containerType(inventory.getContainerType())
                .defaultMinPrice(inventory.getDefaultMinPrice())
                .currentPrice(inventory.getDefaultMinPrice())
                .previousPrice(null)
                .build();
    }

    @Override
    @Transactional
    public CustomerPriceResponse createCustomerPrice(CustomerPriceRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", request.getCustomerId()));
        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", request.getInventoryId()));

        if (customerPriceRepository.existsByCustomerIdAndInventoryId(customer.getId(), inventory.getId())) {
            throw new BadRequestException("Khách hàng '" + customer.getName() + "' đã có bảng giá riêng cho '" + inventory.getContainerType() + "'. Vui lòng dùng PUT để cập nhật.");
        }

        CustomerPriceEntity created = CustomerPriceEntity.builder()
                .customer(customer)
                .inventory(inventory)
                .currentPrice(request.getCurrentPrice())
                .previousPrice(null)
                .build();

        CustomerPriceEntity saved = customerPriceRepository.save(created);
        log.info("Đã thiết lập giá riêng cho khách '{}' - '{}': {} ₫", customer.getName(), inventory.getContainerType(), saved.getCurrentPrice());
        return CustomerPriceResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerPriceResponse updateCustomerPrice(UUID id, CustomerPriceRequest request) {
        CustomerPriceEntity existing = customerPriceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Giá riêng khách hàng", "id", id));

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", request.getCustomerId()));
        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", request.getInventoryId()));

        boolean pairChanged = !existing.getCustomer().getId().equals(customer.getId())
                || !existing.getInventory().getId().equals(inventory.getId());
        if (pairChanged && customerPriceRepository.existsByCustomerIdAndInventoryId(customer.getId(), inventory.getId())) {
            throw new BadRequestException("Đã tồn tại bảng giá riêng cho khách hàng và loại bình này.");
        }

        Double oldPrice = existing.getCurrentPrice();
        Double newPrice = request.getCurrentPrice();
        if (oldPrice != null && Double.compare(oldPrice, newPrice) != 0) {
            existing.setPreviousPrice(oldPrice);
        }

        existing.setCustomer(customer);
        existing.setInventory(inventory);
        existing.setCurrentPrice(newPrice);

        CustomerPriceEntity saved = customerPriceRepository.save(existing);
        log.info("Đã cập nhật giá riêng id={}: cũ={} -> mới={}", id, saved.getPreviousPrice(), saved.getCurrentPrice());
        return CustomerPriceResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerPriceResponse upsertCustomerPrice(CustomerPriceRequest request) {
        Optional<CustomerPriceEntity> existingOpt = customerPriceRepository
                .findByCustomerIdAndInventoryId(request.getCustomerId(), request.getInventoryId());
        if (existingOpt.isPresent()) {
            return updateCustomerPrice(existingOpt.get().getId(), request);
        }
        return createCustomerPrice(request);
    }

    @Override
    @Transactional
    public void deleteCustomerPrice(UUID id) {
        CustomerPriceEntity existing = customerPriceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Giá riêng khách hàng", "id", id));
        customerPriceRepository.delete(existing);
        log.info("Đã xóa cấu hình giá riêng id={}", id);
    }
}
