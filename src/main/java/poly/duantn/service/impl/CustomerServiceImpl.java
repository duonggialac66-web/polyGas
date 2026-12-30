package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CustomerProfileUpdateRequest;
import poly.duantn.dto.CustomerRequest;
import poly.duantn.dto.CustomerResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CustomerService;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.UserService;
import poly.duantn.util.NameHashUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final DataScopeService dataScopeService;
    private final UserService userService;

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        return filterVisible(customerRepository.findAll(), PermissionCode.CUSTOMER_VIEW).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> searchCustomers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllCustomers();
        }

        String trimmed = keyword.trim();
        String normalized = NameHashUtil.normalize(trimmed);

        log.info("Searching customers with keyword='{}', normalized='{}'", trimmed, normalized);

        // 1. Tìm kiếm siêu tốc qua chỉ mục name_hash O(1)
        if (!normalized.isEmpty()) {
            Optional<Customer> exactCustomer = customerRepository.findByNameHash(normalized);
            if (exactCustomer.isPresent()) {
                return filterVisible(Collections.singletonList(exactCustomer.get()), PermissionCode.CUSTOMER_VIEW)
                        .stream().map(this::mapToResponse).collect(Collectors.toList());
            }
        }

        // 2. Tìm kiếm theo tên có dấu hoặc SĐT
        List<Customer> byNameOrPhone = customerRepository.findByNameContainingIgnoreCase(trimmed);
        if (!byNameOrPhone.isEmpty()) {
            return filterVisible(byNameOrPhone, PermissionCode.CUSTOMER_VIEW).stream()
                    .map(this::mapToResponse).collect(Collectors.toList());
        }

        // 3. Quét kiểm tra nameHash chứa từ khóa đã chuẩn hóa hoặc SĐT/Địa chỉ
        List<Customer> allCustomers = customerRepository.findAll();
        List<CustomerResponse> result = new ArrayList<>();
        for (Customer c : allCustomers) {
            boolean matchesHash = (c.getNameHash() != null && !normalized.isEmpty() && c.getNameHash().contains(normalized));
            boolean matchesPhone = (c.getPhone() != null && c.getPhone().contains(trimmed));
            boolean matchesAddress = (c.getAddress() != null && c.getAddress().toLowerCase().contains(trimmed.toLowerCase()));

            if ((matchesHash || matchesPhone || matchesAddress)
                    && dataScopeService.canAccessCustomer(c.getId(), PermissionCode.CUSTOMER_VIEW)) {
                result.add(mapToResponse(c));
            }
        }

        return result;
    }

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new BadRequestException("Tên khách hàng không được để trống");
        }

        String nameHash = NameHashUtil.generateNameHash(request.getName());
        if (customerRepository.existsByNameHash(nameHash)) {
            throw new BadRequestException("Khách hàng với tên tương tự đã tồn tại trong hệ thống (trùng lặp mã nhận diện: " + nameHash + ")");
        }

        Customer customer = Customer.builder()
                .name(request.getName().trim())
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .address(request.getAddress() != null ? request.getAddress().trim() : null)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .customerTier(request.getCustomerTier() != null && !request.getCustomerTier().isBlank()
                        ? request.getCustomerTier().trim().toUpperCase()
                        : "LE")
                .owedEmptyQty(request.getOwedEmptyQty() != null && request.getOwedEmptyQty() >= 0
                        ? request.getOwedEmptyQty()
                        : 0)
                .notes(request.getNotes())
                .nameHash(nameHash)
                .build();

        Customer saved = customerRepository.save(customer);
        dataScopeService.bindCurrentUserToPortfolio(saved.getId());
        log.info("Created new customer id={}, name='{}', nameHash='{}'", saved.getId(), saved.getName(), saved.getNameHash());
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        requireCustomerAccess(id, PermissionCode.CUSTOMER_VIEW);
        return mapToResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getMyProfile(String username) {
        Customer customer = findByUsernameOrThrow(username);
        return mapToResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateMyProfile(String username, CustomerProfileUpdateRequest request) {
        Customer customer = findByUsernameOrThrow(username);

        String newName = request.getName().trim();
        if (!newName.equalsIgnoreCase(customer.getName())) {
            String newHash = NameHashUtil.generateNameHash(newName);
            customerRepository.findByNameHash(newHash)
                    .filter(other -> !other.getId().equals(customer.getId()))
                    .ifPresent(other -> {
                        throw new BadRequestException(
                                "Tên khách hàng này đã được dùng cho hồ sơ khác. Vui lòng chọn tên khác.");
                    });
            customer.setNameHash(newHash);
        }

        customer.setName(newName);
        customer.setPhone(request.getPhone() != null ? request.getPhone().trim() : customer.getPhone());
        customer.setAddress(request.getAddress() != null ? request.getAddress().trim() : customer.getAddress());
        if (request.getLatitude() != null) {
            customer.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            customer.setLongitude(request.getLongitude());
        }
        if (request.getNotes() != null) {
            customer.setNotes(request.getNotes());
        }

        Customer saved = customerRepository.save(customer);
        log.info("Customer self-updated profile id={}, username={}", saved.getId(), username);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(UUID id, CustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        requireCustomerAccess(id, PermissionCode.CUSTOMER_UPDATE);

        // Nếu đổi tên → cập nhật nameHash
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            String newName = request.getName().trim();
            if (!newName.equalsIgnoreCase(customer.getName())) {
                String newHash = NameHashUtil.generateNameHash(newName);
                customerRepository.findByNameHash(newHash)
                        .filter(other -> !other.getId().equals(customer.getId()))
                        .ifPresent(other -> {
                            throw new BadRequestException(
                                    "Tên khách hàng này đã được dùng cho hồ sơ khác. Vui lòng chọn tên khác.");
                        });
                customer.setNameHash(newHash);
            }
            customer.setName(newName);
        }

        if (request.getPhone() != null) {
            customer.setPhone(request.getPhone().trim());
        }
        if (request.getAddress() != null) {
            customer.setAddress(request.getAddress().trim());
        }
        if (request.getLatitude() != null) {
            customer.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            customer.setLongitude(request.getLongitude());
        }
        if (request.getNotes() != null) {
            customer.setNotes(request.getNotes());
        }
        if (request.getCustomerTier() != null && !request.getCustomerTier().isBlank()) {
            customer.setCustomerTier(request.getCustomerTier().trim().toUpperCase());
        }
        if (request.getOwedEmptyQty() != null && request.getOwedEmptyQty() >= 0) {
            customer.setOwedEmptyQty(request.getOwedEmptyQty());
        }

        Customer saved = customerRepository.save(customer);
        log.info("Admin updated customer id={}, name='{}'", saved.getId(), saved.getName());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CustomerResponse toggleCustomerAccountStatus(UUID id) {
        return toggleCustomerAccountStatus(id, null);
    }

    @Override
    @Transactional
    public CustomerResponse toggleCustomerAccountStatus(UUID id, String lockReason) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        User linkedUser = customer.getUser();
        if (linkedUser == null) {
            throw new BadRequestException("Khách hàng '" + customer.getName() + "' chưa có tài khoản đăng nhập Online");
        }
        if (linkedUser.getRole() != Role.CUSTOMER) {
            throw new BadRequestException("Tài khoản liên kết không phải tài khoản CUSTOMER");
        }
        if (linkedUser.getStatus() == UserStatus.ACTIVE) {
            String trimmedReason = lockReason != null ? lockReason.trim() : "";
            if (trimmedReason.isEmpty()) {
                throw new BadRequestException("Vui lòng nhập lý do khóa tài khoản");
            }
            if (trimmedReason.length() > 500) {
                throw new BadRequestException("Lý do khóa tài khoản không được vượt quá 500 ký tự");
            }
            linkedUser.setStatus(UserStatus.INACTIVE);
            linkedUser.setLockReason(trimmedReason);
            userRepository.save(linkedUser);
            if (userService != null && linkedUser.getId() != null) {
                userService.revokeSessions(linkedUser.getId());
            }
        } else {
            linkedUser.setStatus(UserStatus.ACTIVE);
            linkedUser.setLockReason(null);
            linkedUser.setFailedLoginAttempts(0);
            linkedUser.setLockedUntil(null);
            userRepository.save(linkedUser);
        }
        log.info("Admin toggled customer account status: customerId={}, username={}, status={}, lockReason={}",
                id, linkedUser.getUsername(), linkedUser.getStatus(), linkedUser.getLockReason());
        return mapToResponse(customer);
    }

    private Customer findByUsernameOrThrow(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return customerRepository.findByUserUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ khách hàng", "username", username));
    }

    private List<Customer> filterVisible(List<Customer> customers, PermissionCode permission) {
        return customers.stream()
                .filter(c -> dataScopeService.canAccessCustomer(c.getId(), permission))
                .collect(Collectors.toList());
    }

    private void requireCustomerAccess(UUID customerId, PermissionCode permission) {
        if (!dataScopeService.canAccessCustomer(customerId, permission)) {
            throw new BadRequestException("Khách hàng nằm ngoài phạm vi dữ liệu bạn được phép truy cập");
        }
    }

    private CustomerResponse mapToResponse(Customer customer) {
        User linkedUser = customer.getUser();
        boolean isLocked = linkedUser != null && linkedUser.getStatus() == UserStatus.INACTIVE;
        return CustomerResponse.builder()
                .id(customer.getId())
                .userId(linkedUser != null ? linkedUser.getId() : null)
                .username(linkedUser != null ? linkedUser.getUsername() : null)
                .accountStatus(linkedUser != null && linkedUser.getStatus() != null ? linkedUser.getStatus().name() : null)
                .lockReason(isLocked ? linkedUser.getLockReason() : null)
                .name(customer.getName())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .latitude(customer.getLatitude())
                .longitude(customer.getLongitude())
                .customerTier(customer.getCustomerTier())
                .owedEmptyQty(customer.getOwedEmptyQty())
                .avgRefillDays(customer.getAvgRefillDays())
                .lastOrderDate(customer.getLastOrderDate())
                .notes(customer.getNotes())
                .nameHash(customer.getNameHash())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }
}
