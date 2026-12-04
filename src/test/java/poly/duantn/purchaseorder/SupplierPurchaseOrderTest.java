package poly.duantn.purchaseorder;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.*;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.PurchaseOrderServiceImpl;
import poly.duantn.service.impl.SupplierServiceImpl;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SupplierPurchaseOrderTest {

    private static Validator validator;

    @Mock private SupplierRepository supplierRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private SupplierServiceImpl supplierService;
    @InjectMocks private PurchaseOrderServiceImpl purchaseOrderService;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("TC-PO-ENUM: Kiểm tra trạng thái terminal của PurchaseOrderStatus")
    void testPurchaseOrderStatusTerminal() {
        assertFalse(PurchaseOrderStatus.DRAFT.isTerminal());
        assertFalse(PurchaseOrderStatus.CONFIRMED.isTerminal());
        assertTrue(PurchaseOrderStatus.RECEIVED.isTerminal());
        assertTrue(PurchaseOrderStatus.CANCELLED.isTerminal());
    }

    @Test
    @DisplayName("TC-PO-ENTITY: Tính thành tiền dòng nhập và tổng tiền đơn đặt hàng NCC")
    void testPurchaseOrderSubtotalAndTotalCalculation() {
        PurchaseOrderItem item1 = PurchaseOrderItem.builder()
                .quantity(10)
                .unitPrice(250000.0)
                .build();
        item1.calculateSubtotal();

        PurchaseOrderItem item2 = PurchaseOrderItem.builder()
                .quantity(5)
                .unitPrice(800000.0)
                .build();
        item2.calculateSubtotal();

        PurchaseOrder po = PurchaseOrder.builder()
                .orderCode("PO-20261203-001")
                .build();
        po.addItem(item1);
        po.addItem(item2);
        po.recalculateTotalAmount();

        assertEquals(2500000.0, item1.getSubtotal());
        assertEquals(4000000.0, item2.getSubtotal());
        assertEquals(6500000.0, po.getTotalAmount());
        assertSame(po, item1.getPurchaseOrder());
    }

    @Test
    @DisplayName("TC-PO-DTO: Bắt lỗi validation cho SupplierRequest và PurchaseOrderRequest")
    void testDtoValidation() {
        SupplierRequest invalidSupplier = SupplierRequest.builder()
                .name("   ")
                .owedEmptyQty(-1)
                .build();
        Set<ConstraintViolation<SupplierRequest>> supViolations = validator.validate(invalidSupplier);
        assertEquals(2, supViolations.size());

        PurchaseOrderRequest invalidOrder = PurchaseOrderRequest.builder()
                .supplierId(null)
                .items(Collections.emptyList())
                .build();
        Set<ConstraintViolation<PurchaseOrderRequest>> poViolations = validator.validate(invalidOrder);
        assertEquals(2, poViolations.size());
    }

    @Test
    @DisplayName("TC-SUP-CRUD: Tạo mới và xóa mềm nhà cung cấp đã phát sinh đơn")
    void testSupplierCreateAndSoftDelete() {
        UUID supId = UUID.randomUUID();
        SupplierRequest req = SupplierRequest.builder()
                .name("Tổng Công Ty Gas Petrolimex")
                .phone("02838291234")
                .taxCode("0101234567")
                .build();

        when(supplierRepository.existsByNameIgnoreCase("Tổng Công Ty Gas Petrolimex")).thenReturn(false);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            Supplier s = inv.getArgument(0);
            s.setId(supId);
            return s;
        });

        SupplierResponse created = supplierService.createSupplier(req);
        assertEquals(supId, created.getId());
        assertEquals(0, created.getOwedEmptyQty());
        assertTrue(created.getIsActive());

        Supplier entity = Supplier.builder().id(supId).name("Tổng Công Ty Gas Petrolimex").isActive(true).build();
        when(supplierRepository.findById(supId)).thenReturn(Optional.of(entity));
        when(purchaseOrderRepository.existsBySupplierId(supId)).thenReturn(true);

        supplierService.deleteSupplier(supId);
        assertFalse(entity.getIsActive());
        verify(supplierRepository, never()).delete(any());
    }

    @Test
    @DisplayName("TC-PO-CREATE: Tạo đơn đặt hàng NCC hợp lệ và chặn nợ vỏ khi allowEmptyDebt=false")
    void testCreatePurchaseOrderAndEmptyDebtGuard() {
        UUID supId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Supplier supplier = Supplier.builder().id(supId).name("Saigon Petro").isActive(true).build();
        Inventory inv = Inventory.builder().id(invId).containerType("Bình 12kg Xám").build();
        User admin = User.builder().id(userId).username("admin").name("Quản trị viên").role(Role.ADMIN).build();

        when(supplierRepository.findById(supId)).thenReturn(Optional.of(supplier));
        when(inventoryRepository.findById(invId)).thenReturn(Optional.of(inv));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(invoc -> {
            PurchaseOrder p = invoc.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        PurchaseOrderRequest validReq = PurchaseOrderRequest.builder()
                .supplierId(supId)
                .orderDate(LocalDate.of(2026, 12, 3))
                .allowEmptyDebt(false)
                .items(List.of(PurchaseOrderItemRequest.builder()
                        .inventoryId(invId)
                        .quantity(20)
                        .emptyExchangedQty(20)
                        .emptyOwedQty(0)
                        .unitPrice(240000.0)
                        .build()))
                .build();

        PurchaseOrderResponse res = purchaseOrderService.createPurchaseOrder(validReq, "admin");
        assertNotNull(res.getId());
        assertEquals(PurchaseOrderStatus.DRAFT, res.getStatus());
        assertEquals(4800000.0, res.getTotalAmount());
        assertEquals(1, res.getItems().size());

        // Kiểm tra chặn nợ vỏ khi allowEmptyDebt = false
        PurchaseOrderRequest invalidDebtReq = PurchaseOrderRequest.builder()
                .supplierId(supId)
                .allowEmptyDebt(false)
                .items(List.of(PurchaseOrderItemRequest.builder()
                        .inventoryId(invId)
                        .quantity(20)
                        .emptyExchangedQty(15)
                        .emptyOwedQty(5)
                        .unitPrice(240000.0)
                        .build()))
                .build();

        assertThrows(BadRequestException.class,
                () -> purchaseOrderService.createPurchaseOrder(invalidDebtReq, "admin"));
    }
}
