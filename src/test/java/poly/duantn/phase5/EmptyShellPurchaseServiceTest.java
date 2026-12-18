package poly.duantn.phase5;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.EmptyShellPurchaseRequest;
import poly.duantn.dto.EmptyShellPurchaseResponse;
import poly.duantn.entity.EmptyShellPurchase;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.EmptyShellPurchaseRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.impl.EmptyShellPurchaseServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmptyShellPurchaseServiceTest {

    @Mock private EmptyShellPurchaseRepository purchaseRepository;
    @Mock private SupplierInvoiceRepository invoiceRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private UserRepository userRepository;
    @Mock private InventoryService inventoryService;

    private EmptyShellPurchaseServiceImpl service;

    private UUID inventoryId;
    private Inventory inventory;
    private Supplier supplier;
    private User admin;

    @BeforeEach
    void setUp() {
        service = new EmptyShellPurchaseServiceImpl(
                purchaseRepository, invoiceRepository, inventoryRepository,
                supplierRepository, userRepository, inventoryService);

        inventoryId = UUID.randomUUID();
        inventory = Inventory.builder()
                .id(inventoryId)
                .containerType("Bình 12kg")
                .emptyQuantity(10)
                .build();
        supplier = Supplier.builder()
                .id(UUID.randomUUID())
                .name("NCC Vỏ Bình")
                .build();
        admin = User.builder()
                .id(UUID.randomUUID())
                .username("admin")
                .build();

        lenient().when(purchaseRepository.existsByCode(anyString())).thenReturn(false);
        lenient().when(purchaseRepository.save(any(EmptyShellPurchase.class))).thenAnswer(inv -> {
            EmptyShellPurchase p = inv.getArgument(0);
            if (p.getId() == null) {
                p.setId(UUID.randomUUID());
            }
            return p;
        });
        lenient().when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(inv -> {
            SupplierInvoice i = inv.getArgument(0);
            if (i.getId() == null) {
                i.setId(UUID.randomUUID());
            }
            return i;
        });
        lenient().when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
    }

    @Test
    @DisplayName("Mua vỏ trả đủ, không cần NCC: cộng tồn vỏ qua ledger, không tạo hóa đơn công nợ")
    void create_fullPaymentWithoutSupplier_increasesEmptyStockOnly() {
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));

        EmptyShellPurchaseRequest request = EmptyShellPurchaseRequest.builder()
                .inventoryId(inventoryId)
                .quantity(5)
                .unitPrice(20_000.0)
                .paidAmount(100_000.0)
                .purchaseDate(LocalDate.of(2026, 12, 17))
                .note("Mua lẻ")
                .build();

        EmptyShellPurchaseResponse response = service.create(request, "admin");

        assertNotNull(response);
        assertTrue(response.getCode().startsWith("PMV-20261217-"));
        assertEquals(100_000.0, response.getTotalAmount());
        assertEquals(100_000.0, response.getPaidAmount());
        assertEquals(0.0, response.getDebtAmount());
        assertNull(response.getPayableInvoiceId());
        assertEquals("Bình 12kg", response.getContainerType());

        verify(inventoryService).increaseEmptyQuantity(
                eq("Bình 12kg"), eq(5),
                eq(InventoryTransactionType.IMPORT),
                eq(InventoryReferenceType.EMPTY_SHELL_PURCHASE),
                eq(response.getCode()),
                eq("EMPTY_SHELL_PURCHASE:" + response.getCode()),
                anyString(),
                eq(admin.getId()));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Mua vỏ trả trước một phần: tự sinh hóa đơn NCC RECORDED cho phần còn nợ")
    void create_withDebt_createsRecordedPayableInvoice() {
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(supplierRepository.findById(supplier.getId())).thenReturn(Optional.of(supplier));

        EmptyShellPurchaseRequest request = EmptyShellPurchaseRequest.builder()
                .inventoryId(inventoryId)
                .supplierId(supplier.getId())
                .quantity(5)
                .unitPrice(20_000.0)
                .paidAmount(40_000.0)
                .purchaseDate(LocalDate.of(2026, 12, 17))
                .build();

        EmptyShellPurchaseResponse response = service.create(request, "admin");

        assertEquals(100_000.0, response.getTotalAmount());
        assertEquals(40_000.0, response.getPaidAmount());
        assertEquals(60_000.0, response.getDebtAmount());
        assertNotNull(response.getPayableInvoiceId());
        assertEquals(response.getCode(), response.getPayableInvoiceNumber());
        assertEquals(SupplierInvoiceStatus.RECORDED, response.getPayableInvoiceStatus());
        assertEquals("NCC Vỏ Bình", response.getSupplierName());

        ArgumentCaptor<SupplierInvoice> invoiceCaptor = ArgumentCaptor.forClass(SupplierInvoice.class);
        verify(invoiceRepository).save(invoiceCaptor.capture());
        SupplierInvoice invoice = invoiceCaptor.getValue();
        assertEquals(SupplierInvoiceStatus.RECORDED, invoice.getStatus());
        assertEquals(response.getCode(), invoice.getInvoiceNumber());
        assertEquals(60_000.0, invoice.getTotalAmount());
        assertEquals(60_000.0, invoice.getSubtotal());
        assertNotNull(invoice.getEmptyShellPurchase());
        assertEquals(response.getCode(), invoice.getEmptyShellPurchase().getCode());
        assertEquals(supplier.getId(), invoice.getSupplier().getId());
        assertEquals(1, invoice.getItems().size());
        assertEquals(60_000.0, invoice.getItems().get(0).getLineTotal());

        verify(inventoryService).increaseEmptyQuantity(
                eq("Bình 12kg"), eq(5),
                eq(InventoryTransactionType.IMPORT),
                eq(InventoryReferenceType.EMPTY_SHELL_PURCHASE),
                eq(response.getCode()),
                eq("EMPTY_SHELL_PURCHASE:" + response.getCode()),
                anyString(),
                eq(admin.getId()));
    }

    @Test
    @DisplayName("Còn nợ NCC nhưng không chọn NCC: báo lỗi, không cộng kho")
    void create_debtWithoutSupplier_throwsBadRequest() {
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));

        EmptyShellPurchaseRequest request = EmptyShellPurchaseRequest.builder()
                .inventoryId(inventoryId)
                .quantity(2)
                .unitPrice(20_000.0)
                .paidAmount(10_000.0)
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.create(request, "admin"));
        assertTrue(ex.getMessage().contains("nhà cung cấp"));
        verify(purchaseRepository, never()).save(any());
        verify(inventoryService, never()).increaseEmptyQuantity(
                anyString(), anyInt(), any(), any(), anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("Số tiền đã trả vượt thành tiền: báo lỗi")
    void create_paidExceedsTotal_throwsBadRequest() {
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));

        EmptyShellPurchaseRequest request = EmptyShellPurchaseRequest.builder()
                .inventoryId(inventoryId)
                .quantity(2)
                .unitPrice(20_000.0)
                .paidAmount(50_000.0)
                .build();

        assertThrows(BadRequestException.class, () -> service.create(request, "admin"));
        verify(purchaseRepository, never()).save(any());
    }

    @Test
    @DisplayName("Danh sách phiếu mua vỏ lọc theo ngày/NCC và gắn thông tin hóa đơn công nợ")
    void getAll_filtersByDateAndSupplier() {
        EmptyShellPurchase p1 = EmptyShellPurchase.builder()
                .id(UUID.randomUUID()).code("PMV-1")
                .supplier(supplier).inventory(inventory)
                .quantity(5).unitPrice(20_000.0).totalAmount(100_000.0)
                .paidAmount(40_000.0).purchaseDate(LocalDate.of(2026, 12, 17))
                .build();
        EmptyShellPurchase p2 = EmptyShellPurchase.builder()
                .id(UUID.randomUUID()).code("PMV-2")
                .inventory(inventory)
                .quantity(1).unitPrice(10_000.0).totalAmount(10_000.0)
                .paidAmount(10_000.0).purchaseDate(LocalDate.of(2026, 11, 1))
                .build();
        SupplierInvoice invoice = SupplierInvoice.builder()
                .id(UUID.randomUUID())
                .invoiceNumber("PMV-1")
                .status(SupplierInvoiceStatus.RECORDED)
                .emptyShellPurchase(p1)
                .build();
        when(purchaseRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(p2, p1));
        when(invoiceRepository.findByEmptyShellPurchaseIdIn(anyList())).thenReturn(List.of(invoice));

        List<EmptyShellPurchaseResponse> result = service.getAll(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), supplier.getId());

        assertEquals(1, result.size());
        EmptyShellPurchaseResponse item = result.get(0);
        assertEquals("PMV-1", item.getCode());
        assertEquals("PMV-1", item.getPayableInvoiceNumber());
        assertEquals(60_000.0, item.getDebtAmount());
    }

    @Test
    @DisplayName("Mua vỏ từ GRN: tạo phiếu gắn GRN, cộng tồn vỏ và sinh hóa đơn NCC RECORDED cộng dồn")
    void createFromGoodsReceipt_createsLinkedPurchaseAndRecordedInvoice() {
        UUID grnId = UUID.randomUUID();
        GoodsReceiptNote grn = GoodsReceiptNote.builder()
                .id(grnId)
                .receiptCode("GRN-20261218-001")
                .supplier(supplier)
                .build();
        when(invoiceRepository.findByGoodsReceiptId(grnId)).thenReturn(List.of());

        EmptyShellPurchaseResponse response = service.createFromGoodsReceipt(
                grn, inventory, supplier, 7, 25_000.0, "Mua vỏ NCC theo GRN", admin);

        assertNotNull(response);
        assertEquals(grnId, response.getGoodsReceiptId());
        assertEquals("GRN-20261218-001", response.getGoodsReceiptCode());
        assertEquals(7, response.getQuantity());
        assertEquals(25_000.0, response.getUnitPrice());
        assertEquals(175_000.0, response.getTotalAmount());
        assertEquals(175_000.0, response.getDebtAmount());
        assertNotNull(response.getPayableInvoiceId());
        assertEquals(SupplierInvoiceStatus.RECORDED, response.getPayableInvoiceStatus());

        ArgumentCaptor<EmptyShellPurchase> purchaseCaptor = ArgumentCaptor.forClass(EmptyShellPurchase.class);
        verify(purchaseRepository).save(purchaseCaptor.capture());
        assertEquals(grn, purchaseCaptor.getValue().getGoodsReceipt());
        assertEquals(supplier, purchaseCaptor.getValue().getSupplier());

        ArgumentCaptor<SupplierInvoice> invoiceCaptor = ArgumentCaptor.forClass(SupplierInvoice.class);
        verify(invoiceRepository).save(invoiceCaptor.capture());
        SupplierInvoice invoice = invoiceCaptor.getValue();
        assertEquals(SupplierInvoiceStatus.RECORDED, invoice.getStatus());
        assertEquals(grnId, invoice.getGoodsReceipt().getId());
        assertEquals(1, invoice.getItems().size());
        assertEquals(7, invoice.getItems().get(0).getQuantity());
        assertEquals(25_000.0, invoice.getItems().get(0).getUnitPrice());
        assertEquals(175_000.0, invoice.getTotalAmount());

        verify(inventoryService).increaseEmptyQuantity(
                eq("Bình 12kg"), eq(7),
                eq(InventoryTransactionType.IMPORT),
                eq(InventoryReferenceType.EMPTY_SHELL_PURCHASE),
                eq(response.getCode()),
                eq("EMPTY_SHELL_PURCHASE:" + response.getCode()),
                anyString(),
                eq(admin.getId()));
    }
}
