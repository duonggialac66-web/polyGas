package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.PurchaseOrderItemRequest;
import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.dto.PurchaseOrderSupplierResponseRequest;
import poly.duantn.dto.SupplierPriceHistoryResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderDelivery;
import poly.duantn.entity.PurchaseOrderDeliveryItem;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.PurchaseOrderSupplierResponse;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierCylinderTransaction;
import poly.duantn.entity.SupplierItem;
import poly.duantn.entity.SupplierPriceHistory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ApprovalType;
import poly.duantn.entity.enums.DeliveryBatchStatus;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;
import poly.duantn.entity.enums.SupplierPriceSource;
import poly.duantn.entity.enums.SupplierResponseType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderDeliveryRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.PurchaseOrderSupplierResponseRepository;
import poly.duantn.repository.SupplierCylinderTransactionRepository;
import poly.duantn.repository.SupplierItemRepository;
import poly.duantn.repository.SupplierPriceHistoryRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.ApprovalService;
import poly.duantn.service.PurchaseOrderService;
import poly.duantn.service.SupplierCylinderService;
import poly.duantn.service.SupplierItemService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt nghiệp vụ quản lý Đơn đặt nhập hàng từ Nhà cung cấp.
 *
 * <p>Luồng mới: DRAFT → SUBMITTED (chờ duyệt nội bộ) → AWAITING_SUPPLIER
 * (chờ NCC xác nhận) → CONFIRMED (NCC đã xác nhận/chia đợt/báo giá)
 * → PARTIALLY_RECEIVED → RECEIVED. NCC có thể từ chối (REJECTED) hoặc
 * báo giá làm đơn quay lại SUBMITTED để duyệt lại khi vượt ngưỡng.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private static final DateTimeFormatter CODE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final SupplierCylinderService supplierCylinderService;
    private final SupplierItemService supplierItemService;
    private final SupplierCylinderTransactionRepository supplierCylinderTransactionRepository;
    private final ApprovalService approvalService;
    private final PurchaseOrderSupplierResponseRepository supplierResponseRepository;
    private final PurchaseOrderDeliveryRepository deliveryRepository;
    private final SupplierPriceHistoryRepository supplierPriceHistoryRepository;
    private final SupplierItemRepository supplierItemRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAllPurchaseOrders(
            PurchaseOrderStatus status,
            UUID supplierId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    ) {
        List<PurchaseOrder> orders = purchaseOrderRepository.findAll();

        return orders.stream()
                .filter(po -> status == null || po.getStatus() == status)
                .filter(po -> supplierId == null || (po.getSupplier() != null && supplierId.equals(po.getSupplier().getId())))
                .filter(po -> fromDate == null || (po.getOrderDate() != null && !po.getOrderDate().isBefore(fromDate)))
                .filter(po -> toDate == null || (po.getOrderDate() != null && !po.getOrderDate().isAfter(toDate)))
                .filter(po -> {
                    if (keyword == null || keyword.trim().isEmpty()) return true;
                    String kw = keyword.trim().toLowerCase();
                    boolean matchCode = po.getOrderCode() != null && po.getOrderCode().toLowerCase().contains(kw);
                    boolean matchSupplier = po.getSupplier() != null && po.getSupplier().getName() != null
                            && po.getSupplier().getName().toLowerCase().contains(kw);
                    boolean matchNotes = po.getNotes() != null && po.getNotes().toLowerCase().contains(kw);
                    return matchCode || matchSupplier || matchNotes;
                })
                .sorted((p1, p2) -> {
                    if (p1.getOrderDate() != null && p2.getOrderDate() != null) {
                        int dateCmp = p2.getOrderDate().compareTo(p1.getOrderDate());
                        if (dateCmp != 0) return dateCmp;
                    }
                    if (p1.getCreatedAt() != null && p2.getCreatedAt() != null) {
                        return p2.getCreatedAt().compareTo(p1.getCreatedAt());
                    }
                    return 0;
                })
                .map(PurchaseOrderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderById(UUID id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));
        return PurchaseOrderResponse.fromEntity(po);
    }

    @Override
    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, String currentUsername) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", request.getSupplierId()));

        if (Boolean.FALSE.equals(supplier.getIsActive())) {
            throw new BadRequestException("Nhà cung cấp '" + supplier.getName() + "' đang ngừng hoạt động");
        }

        User createdBy = resolveCreator(request.getCreatedById(), currentUsername);
        LocalDate orderDate = request.getOrderDate() != null ? request.getOrderDate() : LocalDate.now();
        String orderCode = resolveOrderCode(request.getOrderCode(), orderDate);
        boolean allowEmptyDebt = Boolean.TRUE.equals(request.getAllowEmptyDebt());

        PurchaseOrder po = PurchaseOrder.builder()
                .orderCode(orderCode)
                .supplier(supplier)
                .createdBy(createdBy)
                .orderDate(orderDate)
                .expectedDate(request.getExpectedDate())
                .status(request.getStatus() != null ? request.getStatus() : PurchaseOrderStatus.DRAFT)
                .allowEmptyDebt(allowEmptyDebt)
                .notes(request.getNotes() != null ? request.getNotes().trim() : null)
                .build();

        populateOrderItems(po, request.getItems(), allowEmptyDebt);
        po.recalculateTotalAmount();

        PurchaseOrder saved = purchaseOrderRepository.save(po);
        log.info("Đã tạo đơn đặt hàng NCC {} cho {} với {} mặt hàng, tổng tiền {}",
                saved.getOrderCode(), supplier.getName(), saved.getItems().size(), saved.getTotalAmount());

        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public PurchaseOrderResponse updatePurchaseOrder(UUID id, PurchaseOrderRequest request, String currentUsername) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new BadRequestException("Chỉ có thể chỉnh sửa đơn đặt hàng ở trạng thái Bản nháp");
        }

        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", request.getSupplierId()));

        if (request.getOrderCode() != null && !request.getOrderCode().trim().isEmpty()) {
            String newCode = request.getOrderCode().trim();
            if (!newCode.equalsIgnoreCase(po.getOrderCode()) && purchaseOrderRepository.existsByOrderCode(newCode)) {
                throw new BadRequestException("Mã đơn đặt hàng NCC '" + newCode + "' đã tồn tại");
            }
            po.setOrderCode(newCode);
        }

        boolean allowEmptyDebt = request.getAllowEmptyDebt() != null
                ? request.getAllowEmptyDebt()
                : Boolean.TRUE.equals(po.getAllowEmptyDebt());

        po.setSupplier(supplier);
        if (request.getOrderDate() != null) {
            po.setOrderDate(request.getOrderDate());
        }
        po.setExpectedDate(request.getExpectedDate());
        po.setAllowEmptyDebt(allowEmptyDebt);
        po.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        po.getItems().clear();
        populateOrderItems(po, request.getItems(), allowEmptyDebt);
        po.recalculateTotalAmount();

        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Đã cập nhật đơn đặt hàng NCC {}", updated.getOrderCode());
        return PurchaseOrderResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public PurchaseOrderResponse updateStatus(UUID id, PurchaseOrderStatus status) {
        if (status == null) {
            throw new BadRequestException("Trạng thái mới không được để trống");
        }

        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() != null && po.getStatus().isTerminal()) {
            throw new BadRequestException("Đơn đặt hàng đã ở trạng thái kết thúc (" + po.getStatus().getLabel() + ")");
        }

        // ✅ Phase 2 - P2-3: Chặn chuyển trạng thái RECEIVED trực tiếp
        // Nhập kho phải thông qua Phiếu nhận hàng (GRN)
        if (status == PurchaseOrderStatus.RECEIVED || status == PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BadRequestException(
                "Không thể chuyển trạng thái sang " + status.getLabel() + " trực tiếp. " +
                "Vui lòng sử dụng chức năng Phiếu nhận hàng (GRN) để nhập kho."
            );
        }

        // Không cho bỏ qua bước ghi nhận phản hồi NCC: CONFIRMED / REJECTED
        // chỉ được tạo từ POST /{id}/supplier-response để lưu vết xác nhận/từ chối.
        if (status == PurchaseOrderStatus.CONFIRMED || status == PurchaseOrderStatus.REJECTED) {
            throw new BadRequestException(
                "Không thể chuyển trạng thái sang " + status.getLabel() + " trực tiếp. " +
                "Vui lòng ghi nhận phản hồi NCC qua chức năng Xác nhận từ NCC."
            );
        }

        // Validate transition
        if (po.getStatus() != null && !po.getStatus().canTransitionTo(status)) {
            throw new BadRequestException(
                String.format("Không thể chuyển từ %s sang %s", 
                    po.getStatus().getLabel(), status.getLabel())
            );
        }

        po.setStatus(status);
        if (status == PurchaseOrderStatus.CLOSED) {
            cancelPendingDeliveries(po);
        }
        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Đã chuyển trạng thái đơn đặt hàng NCC {} -> {}", updated.getOrderCode(), status);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    /**
     * Hủy các đợt giao còn chờ khi đơn bị hủy / đóng sớm để không treo trạng thái "Chờ giao".
     */
    private void cancelPendingDeliveries(PurchaseOrder po) {
        if (po.getDeliveries() == null) {
            return;
        }
        for (PurchaseOrderDelivery delivery : po.getDeliveries()) {
            if (delivery.getStatus() == DeliveryBatchStatus.PENDING) {
                delivery.setStatus(DeliveryBatchStatus.CANCELLED);
            }
        }
    }

    /**
     * Trình duyệt nội bộ đơn đặt hàng (DRAFT → SUBMITTED).
     */
    @Override
    @Transactional
    public PurchaseOrderResponse submit(UUID id, String username) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new BadRequestException("Chỉ có thể trình duyệt đơn ở trạng thái Bản nháp");
        }

        po.setStatus(PurchaseOrderStatus.SUBMITTED);
        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Trình duyệt nội bộ đơn đặt hàng NCC {} bởi {}", updated.getOrderCode(), username);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    /**
     * Duyệt nội bộ đơn đặt hàng (SUBMITTED → AWAITING_SUPPLIER).
     * Vượt ngưỡng sẽ tạo ApprovalRequest PENDING và chặn duyệt.
     */
    @Override
    @Transactional
    public PurchaseOrderResponse approve(UUID id, String username) {
        PurchaseOrder po = purchaseOrderRepository.findByIdForUpdate(id)
                .orElseGet(() -> purchaseOrderRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id)));

        if (po.getStatus() != PurchaseOrderStatus.SUBMITTED) {
            throw new BadRequestException("Chỉ có thể duyệt đơn ở trạng thái Chờ duyệt nội bộ");
        }

        // Phase 6B - P6B-4: kiểm tra ngưỡng phê duyệt (ngưỡng lấy từ chính sách DB)
        boolean exceedsThreshold = approvalService != null && approvalService.checkAndRequest(
                ApprovalType.PURCHASE_ORDER,
                "PurchaseOrder",
                po.getId(),
                po.getTotalAmount(),
                "Duyệt đơn đặt hàng " + po.getOrderCode(),
                username);
        if (exceedsThreshold) {
            throw new BadRequestException(
                    "Đơn đặt hàng vượt hạn mức phê duyệt. Đã tạo yêu cầu chờ duyệt, "
                            + "vui lòng duyệt tại màn Phê duyệt trước khi xác nhận đơn.");
        }

        po.setStatus(PurchaseOrderStatus.AWAITING_SUPPLIER);
        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Duyệt nội bộ đơn đặt hàng NCC {} bởi {}, chuyển sang chờ NCC xác nhận",
                updated.getOrderCode(), username);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    /**
     * Ghi nhận phản hồi từ NCC:
     * - CONFIRM: xác nhận đơn, có thể kèm ngày giao / chia đợt → CONFIRMED
     * - REJECT: từ chối đơn, bắt buộc lý do → REJECTED
     * - QUOTE: báo giá lại, cập nhật đơn giá + lịch sử giá; nếu vượt ngưỡng
     *   quay về SUBMITTED để duyệt lại.
     */
    @Override
    @Transactional
    public PurchaseOrderResponse recordSupplierResponse(UUID id,
                                                       PurchaseOrderSupplierResponseRequest request,
                                                       String username) {
        if (request == null || request.getResponseType() == null) {
            throw new BadRequestException("Vui lòng chọn loại phản hồi từ nhà cung cấp");
        }

        PurchaseOrder po = purchaseOrderRepository.findByIdForUpdate(id)
                .orElseGet(() -> purchaseOrderRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id)));

        if (po.getStatus() != PurchaseOrderStatus.AWAITING_SUPPLIER) {
            throw new BadRequestException("Chỉ có thể ghi nhận phản hồi NCC khi đơn đang ở trạng thái Chờ NCC xác nhận");
        }

        User performedBy = resolveUser(username);
        SupplierResponseType responseType = request.getResponseType();
        String note = trimToNull(request.getNote());

        if (responseType == SupplierResponseType.REJECT && note == null) {
            throw new BadRequestException("Nhà cung cấp từ chối đơn phải kèm lý do");
        }

        switch (responseType) {
            case CONFIRM:
                if (request.getExpectedDate() != null) {
                    po.setExpectedDate(request.getExpectedDate());
                }
                applyDeliveries(po, request.getDeliveries(), request.getExpectedDate());
                syncSupplierPrices(po, po.getItems(), SupplierPriceSource.SUPPLIER_CONFIRM,
                        performedBy, "NCC xác nhận đơn " + po.getOrderCode());
                po.setStatus(PurchaseOrderStatus.CONFIRMED);
                break;
            case REJECT:
                po.setStatus(PurchaseOrderStatus.REJECTED);
                po.setNotes(appendNote(po.getNotes(), "NCC TỪ CHỐI: " + note));
                break;
            case QUOTE:
                applyQuote(po, request.getQuoteItems(), performedBy);
                boolean needApproval = approvalService != null && approvalService.checkAndRequest(
                        ApprovalType.PURCHASE_ORDER,
                        "PurchaseOrder",
                        po.getId(),
                        po.getTotalAmount(),
                        "Duyệt lại đơn đặt hàng " + po.getOrderCode() + " sau báo giá NCC",
                        username);
                if (needApproval) {
                    po.setStatus(PurchaseOrderStatus.SUBMITTED);
                }
                break;
            default:
                throw new BadRequestException("Loại phản hồi NCC không hợp lệ");
        }

        PurchaseOrderSupplierResponse response = PurchaseOrderSupplierResponse.builder()
                .purchaseOrder(po)
                .responseType(responseType)
                .note(note)
                .totalAmount(po.getTotalAmount())
                .performedBy(performedBy)
                .build();
        if (po.getSupplierResponses() == null) {
            po.setSupplierResponses(new ArrayList<>());
        }
        po.getSupplierResponses().add(response);

        PurchaseOrder updated = purchaseOrderRepository.save(po);
        if (supplierResponseRepository != null && updated.getId() != null) {
            // Đảm bảo phản hồi được lưu kể cả khi cascade của PO không kích hoạt
            // (ví dụ PO đang detached trong một số luồng tích hợp).
            try {
                supplierResponseRepository.save(response);
            } catch (Exception ex) {
                log.debug("Không thể lưu riêng phản hồi NCC, dựa vào cascade của PO: {}", ex.getMessage());
            }
        }

        log.info("Ghi nhận phản hồi NCC {} cho đơn {} bởi {}",
                responseType, updated.getOrderCode(), username);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierPriceHistoryResponse> getSupplierPriceHistory(UUID supplierId, UUID inventoryId) {
        if (supplierId == null || supplierPriceHistoryRepository == null) {
            return List.of();
        }
        List<SupplierPriceHistory> history = inventoryId != null
                ? supplierPriceHistoryRepository.findBySupplierIdAndInventoryIdOrderByCreatedAtDesc(supplierId, inventoryId)
                : supplierPriceHistoryRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId);
        if (history == null) {
            return List.of();
        }
        return history.stream()
                .map(SupplierPriceHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Phase 2 - P2-3: Hủy đơn với lý do.
     */
    @Override
    @Transactional
    public PurchaseOrderResponse cancelWithReason(UUID id, String reason, String username) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() != null && po.getStatus().isTerminal()) {
            throw new BadRequestException("Không thể hủy đơn ở trạng thái kết thúc");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new BadRequestException("Phải có lý do khi hủy đơn đặt hàng");
        }

        po.setStatus(PurchaseOrderStatus.CANCELLED);
        cancelPendingDeliveries(po);
        po.setNotes(po.getNotes() != null 
            ? po.getNotes() + " | HỦY: " + reason 
            : "HỦY: " + reason);
        
        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Hủy đơn đặt hàng NCC {} bởi {}: {}", updated.getOrderCode(), username, reason);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public void deletePurchaseOrder(UUID id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() != PurchaseOrderStatus.DRAFT && po.getStatus() != PurchaseOrderStatus.CANCELLED) {
            throw new BadRequestException("Chỉ có thể xóa đơn ở trạng thái Bản nháp (DRAFT) hoặc Đã hủy (CANCELLED)");
        }

        purchaseOrderRepository.delete(po);
        log.info("Đã xóa đơn đặt hàng NCC {}", po.getOrderCode());
    }

    /**
     * Phase 2 - P2-3: ĐÃ BỎ - Logic cộng tồn chuyển sang GoodsReceiptService
     * Method này giữ lại để không vỡ reference cũ, nhưng không làm gì
     * @deprecated Sử dụng GoodsReceiptService.confirm() thay thế
     */
    @Deprecated
    private void applyReceiptToInventory(PurchaseOrder po) {
        log.warn("[PO] applyReceiptToInventory() đã DEPRECATED - sử dụng GoodsReceiptService thay thế");
        // KHÔNG CÒN CỘNG TỒN Ở ĐÂY
        // Tất cả logic nhập kho chuyển sang GoodsReceiptService.confirm()
    }

    private void applyQuote(PurchaseOrder po,
                            List<PurchaseOrderSupplierResponseRequest.QuoteItem> quoteItems,
                            User performedBy) {
        if (quoteItems == null || quoteItems.isEmpty()) {
            throw new BadRequestException("NCC báo giá lại phải có ít nhất một dòng hàng");
        }

        Map<UUID, PurchaseOrderItem> itemById = new LinkedHashMap<>();
        for (PurchaseOrderItem item : po.getItems()) {
            if (item.getId() != null) {
                itemById.put(item.getId(), item);
            }
        }

        List<PurchaseOrderItem> changedItems = new ArrayList<>();
        for (PurchaseOrderSupplierResponseRequest.QuoteItem quote : quoteItems) {
            if (quote == null || quote.getItemId() == null) {
                throw new BadRequestException("Dòng báo giá không hợp lệ");
            }
            PurchaseOrderItem item = itemById.get(quote.getItemId());
            if (item == null) {
                throw new BadRequestException("Dòng hàng báo giá không thuộc đơn đặt hàng này");
            }
            if (quote.getUnitPrice() == null || quote.getUnitPrice() < 0) {
                throw new BadRequestException("Đơn giá báo giá không được âm");
            }

            double oldPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            if (item.getOriginalUnitPrice() == null) {
                item.setOriginalUnitPrice(oldPrice);
            }
            item.setUnitPrice(quote.getUnitPrice());
            item.calculateSubtotal();
            changedItems.add(item);
        }

        po.recalculateTotalAmount();
        syncSupplierPrices(po, changedItems, SupplierPriceSource.SUPPLIER_QUOTE,
                performedBy, "NCC báo giá lại đơn " + po.getOrderCode());
    }

    private void applyDeliveries(PurchaseOrder po,
                                 List<PurchaseOrderSupplierResponseRequest.DeliveryBatch> batches,
                                 LocalDate defaultExpectedDate) {
        if (batches == null || batches.isEmpty()) {
            return;
        }

        Map<UUID, PurchaseOrderItem> itemById = new LinkedHashMap<>();
        for (PurchaseOrderItem item : po.getItems()) {
            if (item.getId() != null) {
                itemById.put(item.getId(), item);
            }
        }

        Map<UUID, Integer> allocated = new HashMap<>();
        if (po.getDeliveries() == null) {
            po.setDeliveries(new ArrayList<>());
        }
        int nextBatchNo = po.getDeliveries().stream()
                .map(PurchaseOrderDelivery::getBatchNo)
                .filter(no -> no != null)
                .max(Integer::compareTo)
                .orElse(0) + 1;

        for (PurchaseOrderSupplierResponseRequest.DeliveryBatch batch : batches) {
            if (batch == null || batch.getItems() == null || batch.getItems().isEmpty()) {
                throw new BadRequestException("Mỗi đợt giao phải có ít nhất một dòng hàng");
            }

            PurchaseOrderDelivery delivery = PurchaseOrderDelivery.builder()
                    .purchaseOrder(po)
                    .batchNo(nextBatchNo++)
                    .expectedDate(batch.getExpectedDate() != null ? batch.getExpectedDate() : defaultExpectedDate)
                    .status(DeliveryBatchStatus.PENDING)
                    .notes(trimToNull(batch.getNotes()))
                    .build();

            for (PurchaseOrderSupplierResponseRequest.DeliveryItem deliveryItem : batch.getItems()) {
                if (deliveryItem == null || deliveryItem.getItemId() == null) {
                    throw new BadRequestException("Dòng hàng trong đợt giao không hợp lệ");
                }
                PurchaseOrderItem poItem = itemById.get(deliveryItem.getItemId());
                if (poItem == null) {
                    throw new BadRequestException("Dòng hàng trong đợt giao không thuộc đơn đặt hàng này");
                }
                int quantity = deliveryItem.getQuantity() != null ? deliveryItem.getQuantity() : 0;
                if (quantity <= 0) {
                    throw new BadRequestException("Số lượng giao trong đợt phải lớn hơn 0");
                }
                int total = allocated.merge(poItem.getId(), quantity, Integer::sum);
                int ordered = poItem.getQuantity() != null ? poItem.getQuantity() : 0;
                if (total > ordered) {
                    throw new BadRequestException("Tổng số lượng các đợt giao của '"
                            + displayName(poItem) + "' vượt quá số lượng đặt (" + ordered + ")");
                }

                delivery.addItem(PurchaseOrderDeliveryItem.builder()
                        .inventory(poItem.getInventory())
                        .gasTypeName(poItem.getGasTypeName())
                        .quantity(quantity)
                        .build());
            }

            po.getDeliveries().add(delivery);
        }

        for (PurchaseOrderItem poItem : po.getItems()) {
            int ordered = poItem.getQuantity() != null ? poItem.getQuantity() : 0;
            int total = allocated.getOrDefault(poItem.getId(), 0);
            if (total != ordered) {
                throw new BadRequestException("Tổng số lượng các đợt giao của '"
                        + displayName(poItem) + "' phải bằng số lượng đặt (" + ordered + ")");
            }
        }
    }

    private void syncSupplierPrices(PurchaseOrder po,
                                    List<PurchaseOrderItem> items,
                                    SupplierPriceSource source,
                                    User performedBy,
                                    String note) {
        if (po.getSupplier() == null || items == null || items.isEmpty()) {
            return;
        }
        if (supplierItemRepository == null) {
            return;
        }

        for (PurchaseOrderItem item : items) {
            if (item == null || item.getGasTypeName() == null || item.getGasTypeName().isBlank()) {
                continue;
            }
            SupplierItem supplierItem = supplierItemRepository
                    .findBySupplierIdAndGasTypeName(po.getSupplier().getId(), item.getGasTypeName().trim())
                    .orElse(null);
            if (supplierItem == null) {
                continue;
            }

            Double oldPrice = supplierItem.getUnitPrice();
            Double newPrice = item.getUnitPrice();
            if (newPrice == null) {
                continue;
            }
            boolean changed = oldPrice == null || Double.compare(oldPrice, newPrice) != 0;

            supplierItem.setUnitPrice(newPrice);
            supplierItem.setLastPriceUpdatedAt(LocalDateTime.now());
            supplierItemRepository.save(supplierItem);

            if (changed && supplierPriceHistoryRepository != null) {
                supplierPriceHistoryRepository.save(SupplierPriceHistory.builder()
                        .supplier(po.getSupplier())
                        .inventory(item.getInventory())
                        .gasTypeName(item.getGasTypeName())
                        .oldUnitPrice(oldPrice)
                        .newUnitPrice(newPrice)
                        .source(source)
                        .purchaseOrder(po)
                        .performedBy(performedBy)
                        .note(note)
                        .build());
            }
        }
    }

    private void populateOrderItems(PurchaseOrder po, List<PurchaseOrderItemRequest> itemRequests, boolean allowEmptyDebt) {
        for (PurchaseOrderItemRequest itemReq : itemRequests) {
            String gasTypeName = itemReq.getGasTypeName();
            Inventory inventory = null;
            // Ưu tiên lookup theo inventoryId nếu có, ngược lại lookup theo gasTypeName
            if (itemReq.getInventoryId() != null) {
                inventory = inventoryRepository.findById(itemReq.getInventoryId()).orElse(null);
            }
            if (inventory == null && gasTypeName != null && !gasTypeName.isBlank()) {
                // ✅ P0-6: Không cần lock ở đây vì chỉ lookup, chưa update
                inventory = inventoryRepository.findByContainerType(gasTypeName.trim()).orElse(null);
            }
            // Tự động tạo mới loại bình trong kho nếu chưa có (flexible import)
            if (inventory == null && gasTypeName != null && !gasTypeName.isBlank()) {
                String newType = gasTypeName.trim();
                if (!inventoryRepository.existsByContainerType(newType)) {
                    inventory = inventoryRepository.save(Inventory.builder()
                            .containerType(newType)
                            .fullQuantity(0)
                            .emptyQuantity(0)
                            .warningThreshold(10)
                            .defaultMinPrice(0.0)
                            .description("Tự động tạo khi lập đơn nhập từ NCC")
                            .build());
                    log.info("Tự động tạo mới tồn kho: {} (chưa có trong danh mục kho)", newType);
                }
            }

            int qty = itemReq.getQuantity() != null ? itemReq.getQuantity() : 0;
            int exchanged = itemReq.getEmptyExchangedQty() != null ? itemReq.getEmptyExchangedQty() : 0;
            int owed = itemReq.getEmptyOwedQty() != null ? itemReq.getEmptyOwedQty() : 0;

            if (exchanged > qty) {
                // Trả vượt quá số nhập: chỉ cho phép khi không phát sinh nợ mới (phần vượt sẽ trừ nợ NCC)
                if (owed > 0) {
                    String displayName = gasTypeName != null ? gasTypeName : (inventory != null ? inventory.getContainerType() : "?");
                    throw new BadRequestException("'" + displayName + "': số vỏ đổi trả vượt quá số bình nhập thì không được phép nợ thêm");
                }
            } else if (exchanged + owed > qty) {
                String displayName = gasTypeName != null ? gasTypeName : (inventory != null ? inventory.getContainerType() : "?");
                throw new BadRequestException("Tổng số vỏ đổi và vỏ nợ của '" + displayName
                        + "' không được vượt quá số lượng bình nhập (" + qty + ")");
            }

            if (!allowEmptyDebt && owed > 0) {
                throw new BadRequestException("Đơn đặt hàng chưa bật cho phép nợ vỏ NCC (allowEmptyDebt = false)");
            }

            double price = itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : 0.0;
            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .gasTypeName(gasTypeName)
                    .inventory(inventory)
                    .quantity(qty)
                    .emptyExchangedQty(exchanged)
                    .emptyOwedQty(owed)
                    .originalUnitPrice(price)
                    .unitPrice(price)
                    .build();
            item.calculateSubtotal();
            po.addItem(item);
        }
    }

    private User resolveCreator(UUID createdById, String currentUsername) {
        if (createdById != null) {
            return userRepository.findById(createdById)
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân sự lập đơn", "id", createdById));
        }
        if (currentUsername != null && !currentUsername.trim().isEmpty()) {
            return userRepository.findByUsername(currentUsername)
                    .orElseThrow(() -> new ResourceNotFoundException("Tài khoản", "username", currentUsername));
        }
        return userRepository.findByUsername("admin")
                .orElseGet(() -> userRepository.findByRole(Role.ADMIN).stream().findFirst()
                        .orElseThrow(() -> new BadRequestException("Không xác định được người lập đơn đặt hàng")));
    }

    private User resolveUser(String username) {
        if (username == null || username.trim().isEmpty() || userRepository == null) {
            return null;
        }
        return userRepository.findByUsername(username).orElse(null);
    }

    private String resolveOrderCode(String requestedCode, LocalDate orderDate) {
        if (requestedCode != null && !requestedCode.trim().isEmpty()) {
            String trimmed = requestedCode.trim();
            if (purchaseOrderRepository.existsByOrderCode(trimmed)) {
                throw new BadRequestException("Mã đơn đặt hàng NCC '" + trimmed + "' đã tồn tại");
            }
            return trimmed;
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "PO-" + orderDate.format(CODE_DATE_FORMAT) + "-" + suffix;
    }

    private String appendNote(String current, String extra) {
        if (extra == null || extra.trim().isEmpty()) {
            return current;
        }
        return current != null && !current.trim().isEmpty()
                ? current + " | " + extra
                : extra;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String displayName(PurchaseOrderItem item) {
        if (item.getGasTypeName() != null && !item.getGasTypeName().isBlank()) {
            return item.getGasTypeName();
        }
        return item.getInventory() != null ? item.getInventory().getContainerType() : "?";
    }
}
