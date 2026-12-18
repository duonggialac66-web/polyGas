package poly.duantn.phase2;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.dto.PurchaseOrderSupplierResponseRequest;
import poly.duantn.dto.SupplierCylinderBalanceResponse;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.*;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.service.ApprovalService;
import poly.duantn.service.EmptyShellPurchaseService;
import poly.duantn.service.InventoryService;
import poly.duantn.service.SupplierCylinderService;
import poly.duantn.service.SupplierItemService;
import poly.duantn.service.impl.ApprovalServiceImpl;
import poly.duantn.service.impl.GoodsReceiptServiceImpl;
import poly.duantn.service.impl.PurchaseOrderServiceImpl;
import poly.duantn.service.impl.SupplierCylinderServiceImpl;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests kiểm chứng luồng mới:
 * Lập PO -> Trình duyệt -> Duyệt nội bộ (AWAITING_SUPPLIER) -> Xác nhận từ NCC (CONFIRM/QUOTE/REJECT, chia đợt, giá gần nhất)
 * -> GRN theo đợt + Kiểm nhận (wrongType, inspectedBy FK, vỏ đổi trả & nợ vỏ) -> Nợ vỏ theo loại bình.
 */
@ExtendWith(MockitoExtension.class)
class SupplierPoConfirmationFlowTest {

    // ===== Shared Mocks (1 mock / type để không nhập nhằng injection) =====
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private SupplierCylinderService supplierCylinderService;
    @Mock private SupplierItemService supplierItemService;
    @Mock private SupplierCylinderTransactionRepository supplierCylinderTransactionRepository;
    @Mock private ApprovalService approvalService;
    @Mock private PurchaseOrderSupplierResponseRepository supplierResponseRepository;
    @Mock private SupplierPriceHistoryRepository supplierPriceHistoryRepository;
    @Mock private SupplierItemRepository supplierItemRepository;

    @Mock private ApprovalPolicyRepository approvalPolicyRepository;
    @Mock private ApprovalRequestRepository approvalRequestRepository;

    @Mock private GoodsReceiptNoteRepository grnRepo;
    @Mock private GoodsReceiptItemRepository grnItemRepo;
    @Mock private InventoryService inventoryService;
    @Mock private PurchaseOrderDeliveryRepository deliveryRepo;
    @Mock private EmptyShellPurchaseService emptyShellPurchaseService;

    @Mock private SupplierCylinderBalanceRepository balanceRepository;

    private PurchaseOrderServiceImpl poService;

    @BeforeEach
    void setUp() {
        poService = new PurchaseOrderServiceImpl(
                purchaseOrderRepository,
                supplierRepository,
                inventoryRepository,
                userRepository,
                supplierCylinderService,
                supplierItemService,
                supplierCylinderTransactionRepository,
                approvalService,
                supplierResponseRepository,
                deliveryRepo,
                supplierPriceHistoryRepository,
                supplierItemRepository
        );
    }

    @Test
    @DisplayName("PO approve: SUBMITTED -> AWAITING_SUPPLIER khi không vượt ngưỡng")
    void approve_transitionsToAwaitingSupplier() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.SUBMITTED);
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(approvalService.checkAndRequest(eq(ApprovalType.PURCHASE_ORDER), eq("PurchaseOrder"), eq(poId),
                anyDouble(), anyString(), eq("admin"))).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PurchaseOrderResponse res = poService.approve(poId, "admin");

        assertEquals(PurchaseOrderStatus.AWAITING_SUPPLIER, res.getStatus());
        verify(purchaseOrderRepository).save(po);
    }

    @Test
    @DisplayName("NCC xác nhận kèm chia nhiều đợt giao, lưu giá gần nhất & lịch sử giá")
    void supplierConfirm_withSplitDeliveriesAndPriceSnapshot() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.AWAITING_SUPPLIER);
        PurchaseOrderItem item = po.getItems().get(0);
        UUID itemId = item.getId();

        User responder = User.builder().id(UUID.randomUUID()).username("nhanvien1").name("Nhân Viên Kho").build();
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(userRepository.findByUsername("nhanvien1")).thenReturn(Optional.of(responder));

        SupplierItem catalog = new SupplierItem();
        catalog.setSupplier(po.getSupplier());
        catalog.setGasTypeName("Bình 12kg");
        catalog.setUnitPrice(280000d);
        when(supplierItemRepository.findBySupplierIdAndGasTypeName(po.getSupplier().getId(), "Bình 12kg"))
                .thenReturn(Optional.of(catalog));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.CONFIRM);
        req.setNote("Giao làm 2 đợt");
        req.setExpectedDate(LocalDate.now().plusDays(2));

        PurchaseOrderSupplierResponseRequest.DeliveryItem d1Item = new PurchaseOrderSupplierResponseRequest.DeliveryItem();
        d1Item.setItemId(itemId);
        d1Item.setQuantity(30);
        PurchaseOrderSupplierResponseRequest.DeliveryBatch batch1 = new PurchaseOrderSupplierResponseRequest.DeliveryBatch();
        batch1.setExpectedDate(LocalDate.now().plusDays(1));
        batch1.setNotes("Đợt 1 sáng");
        batch1.setItems(List.of(d1Item));

        PurchaseOrderSupplierResponseRequest.DeliveryItem d2Item = new PurchaseOrderSupplierResponseRequest.DeliveryItem();
        d2Item.setItemId(itemId);
        d2Item.setQuantity(20);
        PurchaseOrderSupplierResponseRequest.DeliveryBatch batch2 = new PurchaseOrderSupplierResponseRequest.DeliveryBatch();
        batch2.setExpectedDate(LocalDate.now().plusDays(2));
        batch2.setNotes("Đợt 2 chiều");
        batch2.setItems(List.of(d2Item));

        req.setDeliveries(List.of(batch1, batch2));

        PurchaseOrderResponse res = poService.recordSupplierResponse(poId, req, "nhanvien1");

        assertEquals(PurchaseOrderStatus.CONFIRMED, res.getStatus());
        assertEquals(2, po.getDeliveries().size());
        assertEquals(1, po.getDeliveries().get(0).getBatchNo());
        assertEquals(30, po.getDeliveries().get(0).getItems().get(0).getQuantity());
        assertEquals(2, po.getDeliveries().get(1).getBatchNo());
        assertEquals(20, po.getDeliveries().get(1).getItems().get(0).getQuantity());
        assertEquals(300000d, catalog.getUnitPrice());
        verify(supplierItemRepository).save(catalog);
        verify(supplierPriceHistoryRepository).save(any(SupplierPriceHistory.class));
    }

    @Test
    @DisplayName("NCC chia đợt không khớp tổng số lượng đặt sẽ báo lỗi")
    void supplierConfirm_mismatchedBatchTotalThrows() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.AWAITING_SUPPLIER);
        UUID itemId = po.getItems().get(0).getId();

        User responder = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(responder));

        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.CONFIRM);

        PurchaseOrderSupplierResponseRequest.DeliveryItem d1Item = new PurchaseOrderSupplierResponseRequest.DeliveryItem();
        d1Item.setItemId(itemId);
        d1Item.setQuantity(40); // Đặt 50 nhưng chia 40 -> lỗi
        PurchaseOrderSupplierResponseRequest.DeliveryBatch batch1 = new PurchaseOrderSupplierResponseRequest.DeliveryBatch();
        batch1.setItems(List.of(d1Item));
        req.setDeliveries(List.of(batch1));

        assertThrows(BadRequestException.class,
                () -> poService.recordSupplierResponse(poId, req, "admin"));
    }

    @Test
    @DisplayName("NCC báo giá lại giữ originalUnitPrice, cập nhật giá mới, trả PO về SUBMITTED và gọi checkAndRequest")
    void supplierQuote_updatesPricesAndTriggersReapproval() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.AWAITING_SUPPLIER);
        PurchaseOrderItem item = po.getItems().get(0);

        User responder = User.builder().id(UUID.randomUUID()).username("nv").name("NV").build();
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(userRepository.findByUsername("nv")).thenReturn(Optional.of(responder));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        // Giả lập báo giá làm tổng đơn vượt ngưỡng/giá trị đã duyệt → phải duyệt lại
        when(approvalService.checkAndRequest(eq(ApprovalType.PURCHASE_ORDER), eq("PurchaseOrder"),
                eq(poId), anyDouble(), anyString(), eq("nv"))).thenReturn(true);

        SupplierItem catalog = new SupplierItem();
        catalog.setSupplier(po.getSupplier());
        catalog.setGasTypeName("Bình 12kg");
        catalog.setUnitPrice(300000d);
        when(supplierItemRepository.findBySupplierIdAndGasTypeName(po.getSupplier().getId(), "Bình 12kg"))
                .thenReturn(Optional.of(catalog));

        PurchaseOrderSupplierResponseRequest.QuoteItem qi = new PurchaseOrderSupplierResponseRequest.QuoteItem();
        qi.setItemId(item.getId());
        qi.setUnitPrice(320000d);

        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.QUOTE);
        req.setNote("Tăng giá đầu tháng");
        req.setQuoteItems(List.of(qi));

        PurchaseOrderResponse res = poService.recordSupplierResponse(poId, req, "nv");

        assertEquals(PurchaseOrderStatus.SUBMITTED, res.getStatus());
        assertEquals(300000d, item.getOriginalUnitPrice());
        assertEquals(320000d, item.getUnitPrice());
        assertEquals(16000000d, po.getTotalAmount());
        verify(supplierPriceHistoryRepository).save(argThat(h -> h.getSource() == SupplierPriceSource.SUPPLIER_QUOTE
                && Double.valueOf(320000d).equals(h.getNewUnitPrice())));
        verify(approvalService).checkAndRequest(eq(ApprovalType.PURCHASE_ORDER), eq("PurchaseOrder"),
                eq(poId), eq(16000000d), anyString(), eq("nv"));
    }

    @Test
    @DisplayName("NCC báo giá trong ngưỡng: cập nhật giá, lưu lịch sử và giữ AWAITING_SUPPLIER")
    void supplierQuote_withinThreshold_keepsAwaitingSupplier() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.AWAITING_SUPPLIER);
        PurchaseOrderItem item = po.getItems().get(0);
        item.setOriginalUnitPrice(null);

        User responder = User.builder().id(UUID.randomUUID()).username("nv").name("NV").build();
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(userRepository.findByUsername("nv")).thenReturn(Optional.of(responder));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        // Báo giá vẫn trong ngưỡng/giá trị đã duyệt → không cần duyệt lại
        when(approvalService.checkAndRequest(eq(ApprovalType.PURCHASE_ORDER), eq("PurchaseOrder"),
                eq(poId), anyDouble(), anyString(), eq("nv"))).thenReturn(false);

        SupplierItem catalog = new SupplierItem();
        catalog.setSupplier(po.getSupplier());
        catalog.setGasTypeName("Bình 12kg");
        catalog.setUnitPrice(300000d);
        when(supplierItemRepository.findBySupplierIdAndGasTypeName(po.getSupplier().getId(), "Bình 12kg"))
                .thenReturn(Optional.of(catalog));

        PurchaseOrderSupplierResponseRequest.QuoteItem qi = new PurchaseOrderSupplierResponseRequest.QuoteItem();
        qi.setItemId(item.getId());
        qi.setUnitPrice(310000d);

        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.QUOTE);
        req.setNote("Điều chỉnh nhẹ");
        req.setQuoteItems(List.of(qi));

        PurchaseOrderResponse res = poService.recordSupplierResponse(poId, req, "nv");

        assertEquals(PurchaseOrderStatus.AWAITING_SUPPLIER, res.getStatus());
        assertEquals(300000d, item.getOriginalUnitPrice());
        assertEquals(310000d, item.getUnitPrice());
        assertEquals(15500000d, po.getTotalAmount());
        verify(supplierPriceHistoryRepository).save(argThat(h -> h.getSource() == SupplierPriceSource.SUPPLIER_QUOTE
                && Double.valueOf(310000d).equals(h.getNewUnitPrice())));
    }

    @Test
    @DisplayName("NCC từ chối bắt buộc lý do và chuyển REJECTED")
    void supplierReject_requiresReasonAndSetsRejected() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.AWAITING_SUPPLIER);
        User responder = User.builder().id(UUID.randomUUID()).username("nv").build();

        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(userRepository.findByUsername("nv")).thenReturn(Optional.of(responder));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PurchaseOrderSupplierResponseRequest blankReq = new PurchaseOrderSupplierResponseRequest();
        blankReq.setResponseType(SupplierResponseType.REJECT);
        blankReq.setNote("   ");
        assertThrows(BadRequestException.class, () -> poService.recordSupplierResponse(poId, blankReq, "nv"));

        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.REJECT);
        req.setNote("Hết hàng đợt này");
        PurchaseOrderResponse res = poService.recordSupplierResponse(poId, req, "nv");

        assertEquals(PurchaseOrderStatus.REJECTED, res.getStatus());
        assertTrue(po.getNotes().contains("Hết hàng đợt này"));
    }

    @Test
    @DisplayName("ApprovalService yêu cầu duyệt lại nếu báo giá NCC làm vượt mức đã duyệt trước đó")
    void approvalService_reApprovalWhenQuoteIncreasesAmount() {
        ApprovalServiceImpl approvalSvc = new ApprovalServiceImpl(
                approvalPolicyRepository, approvalRequestRepository, userRepository);

        UUID poId = UUID.randomUUID();
        ApprovalPolicy policy = ApprovalPolicy.builder()
                .approvalType(ApprovalType.PURCHASE_ORDER)
                .requireApproval(true)
                .thresholdAmount(50_000_000d)
                .build();
        ApprovalRequest previousApproved = ApprovalRequest.builder()
                .id(UUID.randomUUID())
                .approvalType(ApprovalType.PURCHASE_ORDER)
                .entityType("PurchaseOrder")
                .entityId(poId)
                .amount(60_000_000d)
                .status(ApprovalStatus.APPROVED)
                .build();
        User requester = User.builder().id(UUID.randomUUID()).username("nv").build();

        when(approvalPolicyRepository.findByApprovalType(ApprovalType.PURCHASE_ORDER)).thenReturn(Optional.of(policy));
        when(approvalRequestRepository.findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                "PurchaseOrder", poId, ApprovalType.PURCHASE_ORDER, ApprovalStatus.APPROVED))
                .thenReturn(Optional.of(previousApproved));
        when(approvalRequestRepository.findFirstByEntityTypeAndEntityIdAndApprovalTypeAndStatusOrderByRequestedAtDesc(
                "PurchaseOrder", poId, ApprovalType.PURCHASE_ORDER, ApprovalStatus.PENDING))
                .thenReturn(Optional.empty());
        when(userRepository.findByUsername("nv")).thenReturn(Optional.of(requester));
        when(approvalRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Giá tăng từ 60tr lên 68tr -> phải tạo yêu cầu duyệt mới
        boolean blocked = approvalSvc.checkAndRequest(
                ApprovalType.PURCHASE_ORDER, "PurchaseOrder", poId, 68_000_000d, "Báo giá mới", "nv");

        assertTrue(blocked);
        verify(approvalRequestRepository).save(argThat(r -> Double.valueOf(68_000_000d).equals(r.getAmount())
                && r.getStatus() == ApprovalStatus.PENDING));
    }

    @Test
    @DisplayName("GRN theo đợt: inspect lưu wrongType + inspectedBy FK, confirm cộng hàng đạt, trừ vỏ đổi và ghi nợ vỏ theo loại")
    void grnBatch_inspectAndConfirm_handlesWrongTypeInspectorAndShellDebt() {
        GoodsReceiptServiceImpl grnSvc = new GoodsReceiptServiceImpl(
                grnRepo, grnItemRepo, purchaseOrderRepository, userRepository,
                inventoryService, deliveryRepo, supplierRepository, supplierCylinderService,
                emptyShellPurchaseService);

        UUID poId = UUID.randomUUID();
        UUID deliveryId = UUID.randomUUID();
        UUID grnId = UUID.randomUUID();
        UUID grnItemId = UUID.randomUUID();

        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.CONFIRMED);
        po.setAllowEmptyDebt(true);
        Supplier supplier = po.getSupplier();
        supplier.setOwedEmptyQty(0);
        Inventory inv12 = po.getItems().get(0).getInventory();

        PurchaseOrderDelivery delivery = PurchaseOrderDelivery.builder()
                .id(deliveryId)
                .purchaseOrder(po)
                .batchNo(1)
                .status(DeliveryBatchStatus.PENDING)
                .build();
        delivery.addItem(PurchaseOrderDeliveryItem.builder()
                .inventory(inv12)
                .gasTypeName("Bình 12kg")
                .quantity(30)
                .build());

        User inspector = User.builder().id(UUID.randomUUID()).username("kiemkho").name("Trần Kiểm Kho").build();
        User receiver = User.builder().id(UUID.randomUUID()).username("thukho").name("Lê Thủ Kho").build();

        GoodsReceiptNote grn = GoodsReceiptNote.builder()
                .id(grnId)
                .receiptCode("GRN-20261215-001")
                .purchaseOrder(po)
                .supplier(supplier)
                .delivery(delivery)
                .receivedBy(receiver)
                .status(GoodsReceiptStatus.COUNTING)
                .items(new ArrayList<>())
                .build();
        GoodsReceiptItem grnItem = GoodsReceiptItem.builder()
                .id(grnItemId)
                .inventory(inv12)
                .orderedQuantity(30)
                .actualQuantity(30)
                .unitPrice(300000d)
                .build();
        grn.addItem(grnItem);

        // 1) Inspect: 25 đạt + 3 hỏng + 2 sai YC = 30; trả lại 4 (<= 3+2); đổi 20 vỏ + nợ 5 vỏ
        when(grnRepo.findById(grnId)).thenReturn(Optional.of(grn));
        when(userRepository.findByUsername("kiemkho")).thenReturn(Optional.of(inspector));
        when(grnRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<UUID, Map<String, Integer>> inspectPayload = Map.of(
                grnItemId, Map.of(
                        "good", 25,
                        "damaged", 3,
                        "wrongType", 2,
                        "returned", 4,
                        "emptyExchanged", 20,
                        "emptyOwed", 5
                )
        );
        GoodsReceiptNote inspected = grnSvc.inspect(grnId, inspectPayload, "kiemkho");

        assertEquals(GoodsReceiptStatus.INSPECTED, inspected.getStatus());
        assertEquals(inspector, inspected.getInspectedBy());
        assertNotNull(inspected.getInspectedAt());
        assertEquals(2, grnItem.getWrongTypeQuantity());
        assertEquals(20, grnItem.getEmptyExchangedQuantity());
        assertEquals(5, grnItem.getEmptyOwedQuantity());

        // 2) Confirm: chỉ cộng 25 bình đạt vào kho, giảm 20 vỏ đổi, ghi nợ 5 vỏ NCC, đợt 1 -> RECEIVED
        when(userRepository.findByUsername("thukho")).thenReturn(Optional.of(receiver));
        when(grnRepo.findByPurchaseOrderId(poId)).thenReturn(List.of(grn));

        GoodsReceiptNote confirmed = grnSvc.confirm(grnId, "thukho");

        assertEquals(GoodsReceiptStatus.CONFIRMED, confirmed.getStatus());
        assertEquals(DeliveryBatchStatus.RECEIVED, delivery.getStatus());
        assertEquals(5, supplier.getOwedEmptyQty());
        verify(inventoryService).increaseStock(eq("Bình 12kg"), eq(25),
                eq(InventoryTransactionType.IMPORT), eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grnId.toString()), anyString(), anyString(), eq(receiver.getId()));
        verify(inventoryService).decreaseEmptyQuantity(
                eq("Bình 12kg"), eq(20),
                eq(InventoryTransactionType.RETURN_OUT), eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grnId.toString()), anyString(), anyString(), eq(receiver.getId()));
        verify(supplierCylinderService).recordDebtImport(supplier, po, inv12, 5, 5, receiver);
        verify(deliveryRepo).save(delivery);
    }

    @Test
    @DisplayName("GRN mua vỏ NCC: hệ thống tự tính vỏ nợ, lưu lựa chọn BUY + đơn giá và tạo phiếu mua vỏ thay vì ghi nợ")
    void grnBuyShell_inspectAndConfirm_createsShellPurchaseInsteadOfDebt() {
        GoodsReceiptServiceImpl grnSvc = new GoodsReceiptServiceImpl(
                grnRepo, grnItemRepo, purchaseOrderRepository, userRepository,
                inventoryService, deliveryRepo, supplierRepository, supplierCylinderService,
                emptyShellPurchaseService);

        UUID poId = UUID.randomUUID();
        UUID grnId = UUID.randomUUID();
        UUID grnItemId = UUID.randomUUID();

        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.CONFIRMED);
        po.setAllowEmptyDebt(true);
        Supplier supplier = po.getSupplier();
        supplier.setOwedEmptyQty(0);
        Inventory inv12 = po.getItems().get(0).getInventory();

        User inspector = User.builder().id(UUID.randomUUID()).username("kiemkho").name("Trần Kiểm Kho").build();
        User receiver = User.builder().id(UUID.randomUUID()).username("thukho").name("Lê Thủ Kho").build();

        GoodsReceiptNote grn = GoodsReceiptNote.builder()
                .id(grnId)
                .receiptCode("GRN-20261218-001")
                .purchaseOrder(po)
                .supplier(supplier)
                .receivedBy(receiver)
                .status(GoodsReceiptStatus.COUNTING)
                .items(new ArrayList<>())
                .build();
        GoodsReceiptItem grnItem = GoodsReceiptItem.builder()
                .id(grnItemId)
                .inventory(inv12)
                .orderedQuantity(15)
                .actualQuantity(12)
                .unitPrice(300000d)
                .build();
        grn.addItem(grnItem);

        when(grnRepo.findById(grnId)).thenReturn(Optional.of(grn));
        when(userRepository.findByUsername("kiemkho")).thenReturn(Optional.of(inspector));
        when(grnRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<UUID, Map<String, Integer>> inspectPayload = Map.of(
                grnItemId, Map.of(
                        "good", 10,
                        "damaged", 1,
                        "wrongType", 1,
                        "returned", 1,
                        "emptyExchanged", 3
                )
        );
        GoodsReceiptNote inspected = grnSvc.inspect(
                grnId, inspectPayload, Map.of(),
                Map.of(grnItemId, "BUY"), Map.of(grnItemId, 25_000d), "kiemkho");

        assertEquals(GoodsReceiptStatus.INSPECTED, inspected.getStatus());
        assertEquals(7, grnItem.getEmptyOwedQuantity()); // 10 đạt chuẩn - 3 vỏ đổi trả
        assertEquals("BUY", grnItem.getEmptyDisposition());
        assertEquals(25_000d, grnItem.getEmptyPurchaseUnitPrice());

        when(userRepository.findByUsername("thukho")).thenReturn(Optional.of(receiver));
        when(grnRepo.findByPurchaseOrderId(poId)).thenReturn(List.of(grn));

        GoodsReceiptNote confirmed = grnSvc.confirm(grnId, "thukho");

        assertEquals(GoodsReceiptStatus.CONFIRMED, confirmed.getStatus());
        assertEquals(0, supplier.getOwedEmptyQty());
        verify(supplierCylinderService, never()).recordDebtImport(any(), any(), any(), anyInt(), anyInt(), any());
        verify(emptyShellPurchaseService).createFromGoodsReceipt(
                eq(grn), eq(inv12), eq(supplier), eq(7), eq(25_000d), anyString(), eq(receiver));
        verify(inventoryService).increaseStock(eq("Bình 12kg"), eq(10),
                eq(InventoryTransactionType.IMPORT), eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grnId.toString()), anyString(), anyString(), eq(receiver.getId()));
        verify(inventoryService).decreaseEmptyQuantity(
                eq("Bình 12kg"), eq(3),
                eq(InventoryTransactionType.RETURN_OUT), eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grnId.toString()), anyString(), anyString(), eq(receiver.getId()));
    }

    @Test
    @DisplayName("GRN chọn mua vỏ nhưng thiếu đơn giá hoặc chọn ghi nợ khi PO không cho phép đều báo lỗi")
    void grnInspect_emptyDispositionValidation() {
        GoodsReceiptServiceImpl grnSvc = new GoodsReceiptServiceImpl(
                grnRepo, grnItemRepo, purchaseOrderRepository, userRepository,
                inventoryService, deliveryRepo, supplierRepository, supplierCylinderService,
                emptyShellPurchaseService);

        UUID poId = UUID.randomUUID();
        UUID grnId = UUID.randomUUID();
        UUID grnItemId = UUID.randomUUID();
        PurchaseOrder po = sampleOrder(poId, PurchaseOrderStatus.CONFIRMED);
        po.setAllowEmptyDebt(false);
        Supplier supplier = po.getSupplier();
        Inventory inv12 = po.getItems().get(0).getInventory();

        GoodsReceiptNote grn = GoodsReceiptNote.builder()
                .id(grnId).receiptCode("GRN-20261218-002")
                .purchaseOrder(po).supplier(supplier)
                .status(GoodsReceiptStatus.COUNTING).items(new ArrayList<>()).build();
        grn.addItem(GoodsReceiptItem.builder()
                .id(grnItemId).inventory(inv12)
                .orderedQuantity(5).actualQuantity(5).unitPrice(300000d).build());

        when(grnRepo.findById(grnId)).thenReturn(Optional.of(grn));
        when(userRepository.findByUsername("kiemkho"))
                .thenReturn(Optional.of(User.builder().id(UUID.randomUUID()).username("kiemkho").build()));

        Map<UUID, Map<String, Integer>> payload = Map.of(
                grnItemId, Map.of("good", 5, "damaged", 0, "wrongType", 0, "returned", 0, "emptyExchanged", 0));

        BadRequestException debtError = assertThrows(BadRequestException.class, () -> grnSvc.inspect(
                grnId, payload, Map.of(), Map.of(grnItemId, "DEBT"), Map.of(), "kiemkho"));
        assertTrue(debtError.getMessage().contains("allowEmptyDebt"));

        BadRequestException priceError = assertThrows(BadRequestException.class, () -> grnSvc.inspect(
                grnId, payload, Map.of(), Map.of(grnItemId, "BUY"), Map.of(), "kiemkho"));
        assertTrue(priceError.getMessage().contains("đơn giá mua vỏ"));
    }

    @Test
    @DisplayName("SupplierCylinderServiceImpl theo dõi nợ vỏ tách theo loại bình và hoàn trả khi đổi dư vỏ")
    void supplierCylinderService_tracksPerTypeBalancesAndRepaysOnExchange() {
        SupplierCylinderServiceImpl svc = new SupplierCylinderServiceImpl(
                supplierRepository, supplierCylinderTransactionRepository, userRepository,
                balanceRepository, inventoryRepository);

        UUID supplierId = UUID.randomUUID();
        Supplier supplier = Supplier.builder().id(supplierId).name("Gas An Bình").owedEmptyQty(10).build();
        Inventory inv12 = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg").build();
        User actor = User.builder().id(UUID.randomUUID()).username("admin").build();

        SupplierCylinderBalance balance = SupplierCylinderBalance.builder()
                .id(UUID.randomUUID())
                .supplier(supplier)
                .inventory(inv12)
                .containerType("Bình 12kg")
                .owedQty(6)
                .build();

        when(balanceRepository.findBySupplierIdAndContainerType(supplierId, "Bình 12kg"))
                .thenReturn(Optional.of(balance));

        int repaid = svc.repayEmptyDebtOnExchange(supplier, null, inv12, 8, actor);

        assertEquals(6, repaid); // Chỉ trừ tối đa công nợ loại Bình 12kg (6 vỏ)
        assertEquals(4, supplier.getOwedEmptyQty());
        assertEquals(0, balance.getOwedQty());
        verify(supplierCylinderTransactionRepository).save(argThat(
                t -> t.getTransactionType() == SupplierCylinderTransactionType.RETURN
                        && Integer.valueOf(-6).equals(t.getQuantityChange())
                        && Integer.valueOf(4).equals(t.getBalanceAfter())
        ));

        when(supplierRepository.existsById(supplierId)).thenReturn(true);
        when(balanceRepository.findBySupplierIdOrderByContainerTypeAsc(supplierId)).thenReturn(List.of(balance));
        List<SupplierCylinderBalanceResponse> balances = svc.getBalances(supplierId);
        assertEquals(1, balances.size());
        assertEquals("Bình 12kg", balances.get(0).getContainerType());
    }

    private PurchaseOrder sampleOrder(UUID poId, PurchaseOrderStatus status) {
        Supplier supplier = Supplier.builder()
                .id(UUID.randomUUID())
                .name("PetroVN")
                .owedEmptyQty(0)
                .build();
        Inventory inv12 = Inventory.builder()
                .id(UUID.randomUUID())
                .containerType("Bình 12kg")
                .fullQuantity(10)
                .emptyQuantity(30)
                .build();
        PurchaseOrder po = PurchaseOrder.builder()
                .id(poId)
                .orderCode("PO-20261215-001")
                .supplier(supplier)
                .orderDate(LocalDate.now())
                .expectedDate(LocalDate.now().plusDays(3))
                .status(status)
                .allowEmptyDebt(true)
                .totalAmount(15000000d)
                .items(new ArrayList<>())
                .deliveries(new ArrayList<>())
                .supplierResponses(new ArrayList<>())
                .build();
        PurchaseOrderItem item = PurchaseOrderItem.builder()
                .id(UUID.randomUUID())
                .purchaseOrder(po)
                .inventory(inv12)
                .gasTypeName("Bình 12kg")
                .quantity(50)
                .originalUnitPrice(300000d)
                .unitPrice(300000d)
                .subtotal(15000000d)
                .build();
        po.getItems().add(item);
        return po;
    }
}
