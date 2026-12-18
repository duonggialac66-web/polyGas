package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.entity.Customer;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.impl.DeliveryReportServiceImpl;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 0 - P0-2: Phiếu giao gas lẻ phải trừ tồn và cộng vỏ.
 */
@ExtendWith(MockitoExtension.class)
class DeliveryReportStockTest {

    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private InventoryService inventoryService;

    @InjectMocks private DeliveryReportServiceImpl service;

    @Test
    @DisplayName("TC-P0-2: Tạo phiếu giao gas trừ tồn đầy, gắn key theo phiếu và cộng vỏ rỗng")
    void createReport_decreasesStockAndIncreasesEmpty() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(4).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .emptyReturnedQty(2)
                .unitPrice(100_000.0)
                .total(300_000.0)
                .paymentStatus("PAID")
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(inventoryService.increaseEmptyQuantity(
                eq("12kg"), eq(2),
                eq(InventoryTransactionType.RETURN_IN),
                eq(InventoryReferenceType.DELIVERY_REPORT),
                anyString(), anyString(), anyString(), eq(employee.getId())))
                .thenAnswer(invocation -> {
                    Integer added = invocation.getArgument(1);
                    inventory.setEmptyQuantity(inventory.getEmptyQuantity() + added);
                    return null;
                });
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createReport(request, "shipper01");

        ArgumentCaptor<DeliveryReport> reportCaptor = ArgumentCaptor.forClass(DeliveryReport.class);
        verify(deliveryReportRepository).save(reportCaptor.capture());
        DeliveryReport saved = reportCaptor.getValue();
        assertNotNull(saved.getId());

        // P0-2: trừ tồn đúng loại bình, chứng từ trỏ về chính phiếu vừa tạo
        verify(inventoryService).decreaseStock(
                eq("12kg"),
                eq(3),
                eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.DELIVERY_REPORT),
                eq(saved.getId().toString()),
                eq("DELIVERY_REPORT:" + saved.getId() + ":" + inventoryId + ":OUT"),
                eq("Giao hàng cho khách: Khách B"),
                eq(employee.getId()));

        assertEquals(6, inventory.getEmptyQuantity());
    }

    @Test
    @DisplayName("TC-P0-2/P1-3: Hai phiếu cho cùng loại bình phải dùng 2 idempotency key khác nhau")
    void createReport_secondReportUsesDifferentIdempotencyKey() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .unitPrice(100_000.0)
                .total(300_000.0)
                .paymentStatus("PAID")
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createReport(request, "shipper01");
        service.createReport(request, "shipper01");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(inventoryService, times(2)).decreaseStock(
                eq("12kg"),
                eq(3),
                eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.DELIVERY_REPORT),
                anyString(),
                keyCaptor.capture(),
                anyString(),
                eq(employee.getId()));

        String firstKey = keyCaptor.getAllValues().get(0);
        String secondKey = keyCaptor.getAllValues().get(1);
        assertNotEquals(firstKey, secondKey);
        assertTrue(firstKey.startsWith("DELIVERY_REPORT:"));
        assertTrue(secondKey.startsWith("DELIVERY_REPORT:"));
    }

    @Test
    @DisplayName("TC-P0-2: Thiếu tồn thì không tạo phiếu giao gas")
    void createReport_doesNotSaveWhenStockInsufficient() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder().id(inventoryId).containerType("12kg").fullQuantity(0).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .unitPrice(100_000.0)
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        doThrow(new BadRequestException("Không đủ tồn"))
                .when(inventoryService).decreaseStock(
                        eq("12kg"),
                        eq(3),
                        eq(InventoryTransactionType.EXPORT),
                        eq(InventoryReferenceType.DELIVERY_REPORT),
                        anyString(),
                        anyString(),
                        anyString(),
                        eq(employee.getId()));

        assertThrows(BadRequestException.class, () -> service.createReport(request, "shipper01"));
        verify(deliveryReportRepository, never()).save(any());
    }
}
