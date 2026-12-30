package poly.duantn.phase4;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CylinderDebt;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.CylinderDebtRepository;
import poly.duantn.repository.CylinderTransactionRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.impl.CylinderServiceImpl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Phase 4 - P4-5: Công nợ vỏ = giao ra - thu về; vỏ lạ có tiền bù; đối chiếu.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CylinderServiceTest {

    @Mock private CylinderTransactionRepository transactionRepository;
    @Mock private CylinderDebtRepository debtRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private InventoryService inventoryService;

    @InjectMocks private CylinderServiceImpl service;

    private UUID customerId;
    private Customer customer;
    private Inventory inventory;
    private User actor;
    private final List<CylinderTransaction> ledger = new ArrayList<>();
    private CylinderDebt debtRow;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        customer = Customer.builder().id(customerId).name("Khách A").build();
        inventory = Inventory.builder().id(UUID.randomUUID())
                .containerType("Bình 12kg Xám").emptyQuantity(0).build();
        actor = User.builder().id(UUID.randomUUID()).username("keeper").name("Kho").build();
        debtRow = CylinderDebt.builder()
                .id(UUID.randomUUID()).customer(customer)
                .cylinderType(inventory.getContainerType()).debtQuantity(0).build();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(userRepository.findByUsername("keeper")).thenReturn(Optional.of(actor));
        when(inventoryRepository.findById(inventory.getId())).thenReturn(Optional.of(inventory));
        when(inventoryService.increaseEmptyQuantity(anyString(), anyInt(), anyString()))
                .thenAnswer(i -> {
                    Integer added = i.getArgument(1);
                    inventory.setEmptyQuantity(inventory.getEmptyQuantity() + added);
                    return inventory;
                });
        when(transactionRepository.existsByIdempotencyKey(anyString()))
                .thenAnswer(i -> ledger.stream().anyMatch(tx -> tx.getIdempotencyKey().equals(i.getArgument(0))));
        when(transactionRepository.findByIdempotencyKey(anyString()))
                .thenAnswer(i -> ledger.stream()
                        .filter(tx -> tx.getIdempotencyKey().equals(i.getArgument(0))).findFirst());
        when(transactionRepository.save(any(CylinderTransaction.class))).thenAnswer(i -> {
            CylinderTransaction tx = i.getArgument(0);
            ledger.add(tx);
            return tx;
        });
        when(transactionRepository.findByCustomerIdAndCylinderType(customerId, inventory.getContainerType()))
                .thenAnswer(i -> ledger);
        when(debtRepository.findByCustomerIdAndCylinderType(customerId, inventory.getContainerType()))
                .thenAnswer(i -> Optional.of(debtRow));
        when(debtRepository.save(any(CylinderDebt.class))).thenAnswer(i -> {
            debtRow = i.getArgument(0);
            return debtRow;
        });
    }

    @Test
    @DisplayName("TC-P4-5: Giao 10 vỏ → công nợ 10")
    void giveOut_createsDebt() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 10, 0.0,
                "keeper", "CYL:1");

        assertEquals(10, debtRow.getDebtQuantity());
        verify(transactionRepository).save(argThat(tx ->
                tx.getType() == CylinderTransactionType.GIVE_OUT && tx.getQuantity() == 10));
    }

    @Test
    @DisplayName("TC-P4-5: Thu 6 vỏ tốt + 2 vỏ hỏng → công nợ còn 2")
    void returnShells_reduceDebt() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 10, 0.0,
                "keeper", "CYL:GIVE");

        service.recordReturn(customerId, null, inventory.getId(), null,
                CylinderCondition.GOOD, 6, 0.0, "keeper", "CYL:RET:GOOD");
        service.recordReturn(customerId, null, inventory.getId(), null,
                CylinderCondition.DAMAGED, 2, 0.0, "keeper", "CYL:RET:DAMAGED");

        assertEquals(2, debtRow.getDebtQuantity());
        assertEquals(6, inventory.getEmptyQuantity());
        verify(inventoryService).increaseEmptyQuantity(
                eq(inventory.getContainerType()), eq(6), anyString());
        verify(inventoryService, never()).increaseEmptyQuantity(
                eq(inventory.getContainerType()), eq(2), anyString());
    }

    @Test
    @DisplayName("TC-P4-5: Vỏ lạ có tiền bù, không trừ công nợ loại chuẩn")
    void foreignShell_recordsCompensationWithoutDebtChange() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 3, 0.0,
                "keeper", "CYL:GIVE");
        assertEquals(3, debtRow.getDebtQuantity());

        service.recordReturn(customerId, null, null, null,
                CylinderCondition.FOREIGN, 1, 50_000.0, "keeper", "CYL:FOREIGN");

        assertEquals(3, debtRow.getDebtQuantity());
        ArgumentCaptor<CylinderTransaction> captor = ArgumentCaptor.forClass(CylinderTransaction.class);
        verify(transactionRepository, times(2)).save(captor.capture());
        CylinderTransaction foreign = captor.getAllValues().get(1);
        assertEquals(CylinderCondition.FOREIGN, foreign.getCondition());
        assertEquals(CylinderServiceImpl.FOREIGN_CYLINDER_TYPE, foreign.getCylinderType());
        assertEquals(50_000.0, foreign.getAmount(), 0.001);
        assertNull(foreign.getInventory());
    }

    @Test
    @DisplayName("Vỏ lạ dù client truyền nhầm inventoryId vẫn lưu inventory=null và đồng bộ owedEmptyQty")
    void foreignShell_clearsInventoryAndSyncsCustomerOwedQty() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 4, 0.0,
                "keeper", "CYL:GIVE-SYNC");
        assertEquals(4, customer.getOwedEmptyQty());

        service.recordReturn(customerId, null, inventory.getId(), inventory.getContainerType(),
                CylinderCondition.FOREIGN, 1, 30_000.0, "keeper", "CYL:FOREIGN-WITH-INV");

        ArgumentCaptor<CylinderTransaction> captor = ArgumentCaptor.forClass(CylinderTransaction.class);
        verify(transactionRepository, times(2)).save(captor.capture());
        CylinderTransaction foreign = captor.getAllValues().get(1);
        assertNull(foreign.getInventory());
        assertEquals(CylinderServiceImpl.FOREIGN_CYLINDER_TYPE, foreign.getCylinderType());
        assertEquals(4, customer.getOwedEmptyQty());
    }

    @Test
    @DisplayName("TC-P4-5: Đối chiếu thực tế 7 → ghi bút toán ADJUST và số dư về 7")
    void reconcile_adjustsToActualQuantity() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 10, 0.0,
                "keeper", "CYL:GIVE");

        CylinderDebt result = service.reconcile(customerId, inventory.getContainerType(),
                7, "Đếm lại kho khách", "keeper");

        assertEquals(7, result.getDebtQuantity());
        assertTrue(ledger.stream().anyMatch(tx ->
                tx.getType() == CylinderTransactionType.ADJUST && tx.getQuantity() == -3));
    }

    @Test
    @DisplayName("TC-P4-5: Đối chiếu thiếu lý do bị chặn")
    void reconcile_requiresReason() {
        assertThrows(BadRequestException.class, () -> service.reconcile(
                customerId, inventory.getContainerType(), 5, "  ", "keeper"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P4-5: Retry cùng idempotency key không tạo giao dịch trùng")
    void record_isIdempotent() {
        service.recordGiveOut(customerId, null, inventory.getId(), null, 10, 0.0,
                "keeper", "CYL:SAME");
        service.recordGiveOut(customerId, null, inventory.getId(), null, 10, 0.0,
                "keeper", "CYL:SAME");

        assertEquals(1, ledger.size());
        assertEquals(10, debtRow.getDebtQuantity());
    }
}
