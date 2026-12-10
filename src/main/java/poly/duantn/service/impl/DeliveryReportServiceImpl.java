package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DeliveryReportService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryReportServiceImpl implements DeliveryReportService {

    private final DeliveryReportRepository deliveryReportRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    @Transactional
    public DeliveryReportResponse createReport(DeliveryReportRequest request, String employeeUsername) {
        User employee = userRepository.findByUsername(employeeUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên không tồn tại: " + employeeUsername));

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng không tồn tại"));

        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình không tồn tại"));

        double total = request.getTotal() != null ? request.getTotal() : (request.getQuantity() * request.getUnitPrice());
        double actualReceived = request.getActualReceived() != null ? request.getActualReceived() : 0.0;

        DeliveryReport report = DeliveryReport.builder()
                .employee(employee)
                .customer(customer)
                .customerName(request.getCustomerName() != null ? request.getCustomerName() : customer.getName())
                .inventory(inventory)
                .quantity(request.getQuantity())
                .emptyReturnedQty(request.getEmptyReturnedQty() != null ? request.getEmptyReturnedQty() : 0)
                .unitPrice(request.getUnitPrice())
                .total(total)
                .actualReceived(actualReceived)
                .paymentStatus(request.getPaymentStatus() != null ? PaymentStatus.valueOf(request.getPaymentStatus()) : PaymentStatus.PAID)
                .reportDate(request.getReportDate() != null ? request.getReportDate() : LocalDate.now())
                .notes(request.getNotes())
                .receiptUrl(request.getReceiptUrl())
                .build();

        DeliveryReport saved = deliveryReportRepository.save(report);
        log.info("Shipper {} tạo báo cáo giao gas cho khách {}: {} bình {}", employeeUsername, customer.getName(), request.getQuantity(), inventory.getContainerType());

        return DeliveryReportResponse.fromEntity(saved);
    }

    @Override
    public List<DeliveryReportResponse> getMyReports(String employeeUsername) {
        User employee = userRepository.findByUsername(employeeUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên không tồn tại: " + employeeUsername));

        List<DeliveryReport> reports = deliveryReportRepository.findByEmployeeOrderByReportDateDesc(employee);
        return reports.stream().map(DeliveryReportResponse::fromEntity).toList();
    }

    @Override
    public DeliveryReportResponse getReportById(UUID reportId) {
        DeliveryReport report = deliveryReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Báo cáo giao gas không tồn tại"));
        return DeliveryReportResponse.fromEntity(report);
    }

}
