package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.*;
import poly.duantn.entity.Customer;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerTier;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.JwtUtil;
import poly.duantn.service.CustomerRegistrationService;
import poly.duantn.util.NameHashUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerRegistrationServiceImpl implements CustomerRegistrationService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public CustomerRegisterResponse registerCustomer(CustomerRegisterRequest request) {
        String username = request.getUsername().trim();
        String phone = request.getPhone().trim();
        String name = request.getName().trim();
        CustomerTier tier = request.resolveTier();

        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Tên đăng nhập '" + username + "' đã tồn tại");
        }

        // Kiểm tra an toàn bằng findAllByPhone tránh lỗi IncorrectResultSizeDataAccessException khi danh bạ cũ có nhiều bản ghi trùng SĐT
        List<Customer> customersWithPhone = customerRepository.findAllByPhone(phone);
        boolean phoneAlreadyRegistered = customersWithPhone.stream().anyMatch(c -> c.getUser() != null);
        if (phoneAlreadyRegistered) {
            throw new BadRequestException("Số điện thoại '" + phone + "' đã được đăng ký tài khoản khách hàng");
        }
        Optional<Customer> existingByPhone = customersWithPhone.stream().findFirst();

        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(request.getPassword()))
                .name(name)
                .role(Role.CUSTOMER)
                .phone(phone)
                .status(UserStatus.ACTIVE)
                .baseSalary(0.0)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer;
        if (existingByPhone.isPresent()) {
            // Liên kết hồ sơ khách hàng có sẵn với tài khoản đăng nhập mới
            customer = existingByPhone.get();
            customer.setUser(savedUser);
            customer.setName(name);
            customer.setAddress(request.getAddress().trim());
            if (request.getLatitude() != null) customer.setLatitude(request.getLatitude());
            if (request.getLongitude() != null) customer.setLongitude(request.getLongitude());
            customer.setCustomerTier(tier.name());
            if (request.getNotes() != null) customer.setNotes(request.getNotes());
        } else {
            String uniqueNameHash = resolveUniqueNameHash(name, phone);
            customer = Customer.builder()
                    .user(savedUser)
                    .name(name)
                    .phone(phone)
                    .address(request.getAddress().trim())
                    .latitude(request.getLatitude())
                    .longitude(request.getLongitude())
                    .customerTier(tier.name())
                    .owedEmptyQty(0)
                    .notes(request.getNotes())
                    .nameHash(uniqueNameHash)
                    .build();
        }
        Customer savedCustomer = customerRepository.save(customer);

        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", savedUser.getRole().name());
        claims.put("userId", savedUser.getId().toString());
        claims.put("name", savedUser.getName());
        claims.put("customerId", savedCustomer.getId().toString());
        String token = jwtUtil.generateToken(claims, savedUser.getUsername());

        CustomerResponse customerResponse = CustomerResponse.builder()
                .id(savedCustomer.getId())
                .userId(savedUser.getId())
                .name(savedCustomer.getName())
                .phone(savedCustomer.getPhone())
                .address(savedCustomer.getAddress())
                .latitude(savedCustomer.getLatitude())
                .longitude(savedCustomer.getLongitude())
                .customerTier(savedCustomer.getCustomerTier())
                .owedEmptyQty(savedCustomer.getOwedEmptyQty())
                .avgRefillDays(savedCustomer.getAvgRefillDays())
                .lastOrderDate(savedCustomer.getLastOrderDate())
                .notes(savedCustomer.getNotes())
                .nameHash(savedCustomer.getNameHash())
                .createdAt(savedCustomer.getCreatedAt())
                .updatedAt(savedCustomer.getUpdatedAt())
                .build();

        log.info("Đã đăng ký tài khoản Khách hàng mới: username={}, customerId={}, tier={}",
                savedUser.getUsername(), savedCustomer.getId(), tier.name());

        return CustomerRegisterResponse.builder()
                .token(token)
                .expiresIn(jwtUtil.getExpirationMs())
                .user(UserResponse.fromEntity(savedUser))
                .customer(customerResponse)
                .build();
    }

    private String resolveUniqueNameHash(String name, String phone) {
        String baseHash = NameHashUtil.generateNameHash(name);
        if (baseHash.isEmpty()) {
            baseHash = "kh-" + phone;
        }
        if (!customerRepository.existsByNameHash(baseHash)) {
            return baseHash;
        }
        String phoneSuffix = phone.length() >= 4 ? phone.substring(phone.length() - 4) : phone;
        String withPhone = baseHash + "-" + phoneSuffix;
        if (!customerRepository.existsByNameHash(withPhone)) {
            return withPhone;
        }
        return baseHash + "-" + System.currentTimeMillis();
    }
}
