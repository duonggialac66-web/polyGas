package poly.duantn.phase5;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import poly.duantn.dto.SupplierInvoiceReconciliationResponse;
import poly.duantn.dto.SupplierInvoiceRequest;
import poly.duantn.entity.GoodsReceiptItem;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.GoodsReceiptNoteRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.SupplierInvoiceServiceImpl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 5 - P5-4: Hóa đơn NCC — GRN 100 bình + VAT, lệch GRN cần lý do,
 * hủy hóa đơn giảm công nợ phải trả, 1 GRN nhiều hóa đơn.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SupplierInvoiceFlowTest {

    @Mock private SupplierInvoiceRepository invoiceRepository;
    @Mock private GoodsReceiptNoteRepository goodsReceiptRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private SupplierInvoiceServiceImpl service;

    private final List<SupplierInvoice> store = new ArrayList<>();
    private Supplier supplier;
    private User keeper;
    private Inventory inventory;
    private GoodsReceiptNote confirmedGrn;

    @BeforeEach
    void setUp() {
        store.clear();
        supplier = Supplier.builder().id(UUID.randomUUID()).name("NCC Gas Miền Nam").build();
        keeper = User.builder().id(UUID.randomUUID()).username("keeper").name("Thủ kho").build();
        inventory = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg").build();

        confirmedGrn = GoodsReceiptNote.builder()
                .id(UUID.randomUUID())
                .receiptCode("GRN-P5-001")
                .supplier(supplier)
                .status(GoodsReceiptStatus.CONFIRMED)
                .build();
        confirmedGrn.addItem(GoodsReceiptItem.builder()
                .id(UUID.randomUUID())
                .inventory(inventory)
                .goodQuantity(100)
                .unitPrice(100_000.0)
                .build());

        when(goodsReceiptRepository.findById(confirmedGrn.getId())).thenReturn(Optional.of(confirmedGrn));
        when(supplierRepository.findById(supplier.getId())).thenReturn(Optional.of(supplier));
        when(inventoryRepository.findById(inventory.getId())).thenReturn(Optional.of(inventory));
        when(userRepository.findByUsername("keeper")).thenReturn(Optional.of(keeper));

        when(invoiceRepository.existsBySupplierIdAndInvoiceNumber(any(), anyString()))
                .thenAnswer(i -> store.stream().anyMatch(invoice ->
                        invoice.getSupplier() != null
                                && invoice.getSupplier().getId().equals(i.getArgument(0))
                                && invoice.getInvoiceNumber().equals(i.getArgument(1))));
        when(invoiceRepository.save(any(SupplierInvoice.class))).thenAnswer(i -> {
            SupplierInvoice invoice = i.getArgument(0);
            if (invoice.getId() == null) {
                invoice.setId(UUID.randomUUID());
            }
            if (!store.contains(invoice)) {
                store.add(invoice);
            }
            return invoice;
        });
        when(invoiceRepository.findById(any()))
                .thenAnswer(i -> store.stream()
                        .filter(invoice -> invoice.getId().equals(i.getArgument(0)))
                        .findFirst());
        when(invoiceRepository.findByStatus(any()))
                .thenAnswer(i -> store.stream()
                        .filter(invoice -> invoice.getStatus() == i.getArgument(0))
                        .toList());
        when(invoiceRepository.findBySupplierIdAndStatus(any(), any()))
                .thenAnswer(i -> store.stream()
                        .filter(invoice -> invoice.getSupplier() != null
                                && invoice.getSupplier().getId().equals(i.getArgument(0))
                                && invoice.getStatus() == i.getArgument(1))
                        .toList());
    }

    @Test
    @DisplayName("TC-P5-4: GRN 100 bình → hóa đơn 100 + VAT 10% đúng tổng tiền")
    void createFromGrn_calculatesVat() {
        SupplierInvoice invoice = service.create(grnRequest("INV-001", 10.0), "keeper");

        assertEquals(SupplierInvoiceStatus.DRAFT, invoice.getStatus());
        assertEquals(supplier.getId(), invoice.getSupplier().getId());
        assertEquals(confirmedGrn.getId(), invoice.getGoodsReceipt().getId());
        assertEquals(1, invoice.getItems().size());
        assertEquals(100, invoice.getItems().get(0).getQuantity());
        assertEquals(10_000_000.0, invoice.getSubtotal(), 0.001);
        assertEquals(1_000_000.0, invoice.getVatAmount(), 0.001);
        assertEquals(11_000_000.0, invoice.getTotalAmount(), 0.001);
        verify(invoiceRepository).save(invoice);
    }

    @Test
    @DisplayName("TC-P5-4: Không tạo hóa đơn từ GRN chưa CONFIRMED")
    void createFromGrn_requiresConfirmedReceipt() {
        GoodsReceiptNote inspected = GoodsReceiptNote.builder()
                .id(UUID.randomUUID())
                .receiptCode("GRN-DRAFT")
                .supplier(supplier)
                .status(GoodsReceiptStatus.INSPECTED)
                .build();
        inspected.addItem(GoodsReceiptItem.builder()
                .inventory(inventory).goodQuantity(10).unitPrice(100_000.0).build());
        when(goodsReceiptRepository.findById(inspected.getId())).thenReturn(Optional.of(inspected));

        SupplierInvoiceRequest request = SupplierInvoiceRequest.builder()
                .invoiceNumber("INV-DRAFT")
                .invoiceDate(LocalDate.now())
                .goodsReceiptId(inspected.getId())
                .build();

        assertThrows(BadRequestException.class, () -> service.create(request, "keeper"));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P5-4: Hóa đơn lệch GRN phải có lý do mới được ghi nhận")
    void record_requiresReasonWhenInvoiceDiffersFromGrn() {
        SupplierInvoiceRequest request = grnRequest("INV-DIFF", 10.0);
        request.setItems(List.of(SupplierInvoiceRequest.Item.builder()
                .inventoryId(inventory.getId())
                .quantity(90)
                .unitPrice(110_000.0)
                .vatRate(10.0)
                .build()));

        SupplierInvoice invoice = service.create(request, "keeper");
        SupplierInvoiceReconciliationResponse reconciliation = service.reconcile(invoice.getId());
        assertFalse(reconciliation.isMatched());
        assertEquals(900_000.0, reconciliation.getDifference(), 0.001);

        assertThrows(BadRequestException.class, () -> service.record(invoice.getId(), "keeper"));

        invoice.setNote("Giá nhập tăng theo thỏa thuận");
        SupplierInvoice recorded = service.record(invoice.getId(), "keeper");
        assertEquals(SupplierInvoiceStatus.RECORDED, recorded.getStatus());
        assertEquals("keeper", recorded.getRecordedBy().getUsername());
        assertNotNull(recorded.getRecordedAt());
    }

    @Test
    @DisplayName("TC-P5-4: Ghi nhận → công nợ phải trả; thanh toán → giảm công nợ")
    void payableLifecycle_recordThenPay() {
        SupplierInvoice invoice = service.create(manualRequest("INV-PAY", 10, 200_000.0, 10.0), "keeper");
        assertEquals(2_200_000.0, invoice.getTotalAmount(), 0.001);

        service.record(invoice.getId(), "keeper");
        assertEquals(1, service.getPayables(null).size());
        assertEquals(2_200_000.0, service.getPayableTotal(null), 0.001);

        SupplierInvoice paid = service.markPaid(invoice.getId(), "keeper");
        assertEquals(SupplierInvoiceStatus.PAID, paid.getStatus());
        assertNotNull(paid.getPaidAt());
        assertTrue(service.getPayables(null).isEmpty());
        assertEquals(0.0, service.getPayableTotal(null), 0.001);

        assertThrows(BadRequestException.class, () -> service.cancel(invoice.getId(), "sai", "keeper"));
    }

    @Test
    @DisplayName("TC-P5-4: Hủy hóa đơn phải có lý do và loại khỏi công nợ phải trả")
    void cancel_requiresReasonAndRemovesPayable() {
        SupplierInvoice invoice = service.create(manualRequest("INV-CANCEL", 5, 100_000.0, 0.0), "keeper");
        service.record(invoice.getId(), "keeper");
        assertEquals(1, service.getPayables(null).size());

        assertThrows(BadRequestException.class,
                () -> service.cancel(invoice.getId(), "   ", "keeper"));

        SupplierInvoice cancelled = service.cancel(invoice.getId(), "NCC xuất sai", "keeper");
        assertEquals(SupplierInvoiceStatus.CANCELLED, cancelled.getStatus());
        assertTrue(cancelled.getNote().contains("NCC xuất sai"));
        assertTrue(service.getPayables(null).isEmpty());
    }

    @Test
    @DisplayName("TC-P5-4: Một GRN có thể có nhiều hóa đơn khác số")
    void oneGrn_supportsMultipleInvoices() {
        service.create(grnRequest("INV-MULTI-1", 0.0), "keeper");
        service.create(grnRequest("INV-MULTI-2", 0.0), "keeper");

        assertEquals(2, store.size());
        assertTrue(store.stream().allMatch(invoice -> invoice.getGoodsReceipt() != null
                && invoice.getGoodsReceipt().getId().equals(confirmedGrn.getId())));
    }

    @Test
    @DisplayName("TC-P5-4: Trùng số hóa đơn của cùng NCC bị chặn")
    void duplicateInvoiceNumber_isRejected() {
        service.create(grnRequest("INV-DUP", 0.0), "keeper");

        assertThrows(BadRequestException.class,
                () -> service.create(grnRequest("INV-DUP", 0.0), "keeper"));
    }

    @Test
    @DisplayName("TC-P5-4: Số lượng hóa đơn vượt hàng tốt thực nhận bị chặn")
    void invoiceQuantityAboveGoodQuantity_isRejected() {
        SupplierInvoiceRequest request = grnRequest("INV-OVER", 0.0);
        request.setItems(List.of(SupplierInvoiceRequest.Item.builder()
                .inventoryId(inventory.getId())
                .quantity(101)
                .unitPrice(100_000.0)
                .build()));

        assertThrows(BadRequestException.class, () -> service.create(request, "keeper"));
        verify(invoiceRepository, never()).save(any());
    }

    private SupplierInvoiceRequest grnRequest(String invoiceNumber, double vatRate) {
        return SupplierInvoiceRequest.builder()
                .invoiceNumber(invoiceNumber)
                .invoiceDate(LocalDate.now())
                .goodsReceiptId(confirmedGrn.getId())
                .vatRate(vatRate)
                .build();
    }

    private SupplierInvoiceRequest manualRequest(String invoiceNumber, int quantity,
                                                 double unitPrice, double vatRate) {
        return SupplierInvoiceRequest.builder()
                .invoiceNumber(invoiceNumber)
                .invoiceDate(LocalDate.now())
                .supplierId(supplier.getId())
                .vatRate(vatRate)
                .items(List.of(SupplierInvoiceRequest.Item.builder()
                        .inventoryId(inventory.getId())
                        .quantity(quantity)
                        .unitPrice(unitPrice)
                        .build()))
                .build();
    }
}
