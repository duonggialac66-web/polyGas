package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.PurchaseOrderItemRequest;
import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierCylinderTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.SupplierCylinderTransactionRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.PurchaseOrderService;
import poly.duantn.service.SupplierCylinderService;
import poly.duantn.service.SupplierItemService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt nghiệp vụ quản lý Đơn đặt nhập hàng từ Nhà cung cấp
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

        if (po.getStatus() != null && po.getStatus().isTerminal()) {
            throw new BadRequestException("Không thể chỉnh sửa đơn đặt hàng đã ở trạng thái " + po.getStatus().getLabel());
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
        if (request.getStatus() != null) {
            po.setStatus(request.getStatus());
        }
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

        // Nhận hàng: cộng tồn kho bình đầy, trừ vỏ đổi trả và ghi nhận vỏ còn nợ NCC
        if (status == PurchaseOrderStatus.RECEIVED) {
            applyReceiptToInventory(po);
        }

        po.setStatus(status);
        PurchaseOrder updated = purchaseOrderRepository.save(po);
        log.info("Đã chuyển trạng thái đơn đặt hàng NCC {} -> {}", updated.getOrderCode(), status);
        return PurchaseOrderResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public void deletePurchaseOrder(UUID id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", id));

        if (po.getStatus() == PurchaseOrderStatus.CONFIRMED || po.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new BadRequestException("Chỉ có thể xóa đơn ở trạng thái Bản nháp (DRAFT) hoặc Đã hủy (CANCELLED)");
        }

        purchaseOrderRepository.delete(po);
        log.info("Đã xóa đơn đặt hàng NCC {}", po.getOrderCode());
    }

    /**
     * Đồng bộ tồn kho khi đơn đặt hàng NCC được chuyển sang RECEIVED:
     * - Cộng số bình đầy nhập về kho
     * - Trừ số vỏ đã đổi trả NCC (không xuống dưới 0)
     * - Cộng dồn số vỏ còn nợ vào hồ sơ nhà cung cấp
     */
    private void applyReceiptToInventory(PurchaseOrder po) {
        if (po.getItems() == null || po.getItems().isEmpty()) {
            return;
        }

        Supplier supplier = po.getSupplier();
        int totalOwedToSupplier = 0;
        int totalDebtReduction = 0;
        // Số dư vỏ hiện tại của NCC, cộng dần để mỗi dòng sổ vỏ đều có balanceAfter chính xác
        int runningOwedBalance = supplier != null && supplier.getOwedEmptyQty() != null
                ? supplier.getOwedEmptyQty()
                : 0;

        for (PurchaseOrderItem item : po.getItems()) {
            // Lookup Inventory theo gasTypeName (khớp containerType)
            Inventory inventory = item.getInventory();
            if (inventory == null && item.getGasTypeName() != null) {
                inventory = inventoryRepository.findByContainerType(item.getGasTypeName().trim()).orElse(null);
            }
            // Tự động tạo mới loại bình trong kho nếu chưa có (flexible import)
            if (inventory == null && item.getGasTypeName() != null && !item.getGasTypeName().isBlank()) {
                String newType = item.getGasTypeName().trim();
                inventory = inventoryRepository.save(Inventory.builder()
                        .containerType(newType)
                        .fullQuantity(0)
                        .emptyQuantity(0)
                        .warningThreshold(10)
                        .defaultMinPrice(0.0)
                        .description("Tự động tạo khi nhập hàng từ NCC")
                        .build());
                log.info("Tự động tạo mới tồn kho: {} (chưa có trong danh mục kho)", newType);
            }
            if (inventory == null) {
                log.warn("Bỏ qua dòng nhập kho: không xác định được loại bình cho gasTypeName={}", item.getGasTypeName());
                continue;
            }
            // Gán lại inventory vào item để các thao tác sau (sổ vỏ, nhật ký kho) hoạt động đúng
            item.setInventory(inventory);

            int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
            int exchanged = item.getEmptyExchangedQty() != null ? item.getEmptyExchangedQty() : 0;
            int owed = item.getEmptyOwedQty() != null ? item.getEmptyOwedQty() : 0;

            int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
            int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

            // Xử lý trả vỏ: nếu trả vượt quá số nhập thì phần vượt trừ nợ NCC trước, còn lại cộng tồn kho vỏ rỗng
            int excessOverReceived = Math.max(0, exchanged - quantity);
            int debtReduction = 0;
            int excessAfterDebt = 0;
            if (excessOverReceived > 0 && runningOwedBalance > 0) {
                debtReduction = Math.min(excessOverReceived, runningOwedBalance);
                excessAfterDebt = excessOverReceived - debtReduction;
                runningOwedBalance -= debtReduction;
            }

            inventory.setFullQuantity(fullBefore + quantity);
            // Vỏ rỗng trong kho: trừ phần trả NCC (không vượt quá tồn), cộng phần vượt sau khi trừ nợ
            int newEmptyQty = Math.max(0, emptyBefore - (exchanged - excessOverReceived)) + excessAfterDebt;
            inventory.setEmptyQuantity(newEmptyQty);

            // Cập nhật giá vốn bình quân gia quyền khi nhập kho
            double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            if (unitPrice > 0 && quantity > 0) {
                double oldCost = inventory.getCostPrice() != null ? inventory.getCostPrice() : 0.0;
                double newCost = (fullBefore * oldCost + quantity * unitPrice) / (fullBefore + quantity);
                inventory.setCostPrice(newCost);
                log.debug("Cập nhật giá vốn {}: {} ₫ -> {} ₫", inventory.getContainerType(), (long) oldCost, (long) newCost);
            }

            inventory.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inventory);

            totalOwedToSupplier += owed;
            totalDebtReduction += debtReduction;

            // Ghi sổ công nợ vỏ NCC cho riêng loại bình này để đối chiếu được chi tiết
            if (supplier != null && owed > 0) {
                runningOwedBalance += owed;
                supplierCylinderService.recordDebtImport(
                        supplier, po, inventory, owed, runningOwedBalance, null);
            }

            log.info("Nhập kho {}: +{} bình đầy, -{} vỏ đổi, trừ nợ {} vỏ",
                    inventory.getContainerType(), quantity, exchanged, debtReduction);
        }

        // Ghi giao dịch RETURN cho phần trừ nợ NCC (exchanged > received)
        if (supplier != null && totalDebtReduction > 0) {
            for (PurchaseOrderItem item : po.getItems()) {
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                int exc = item.getEmptyExchangedQty() != null ? item.getEmptyExchangedQty() : 0;
                int excess = Math.max(0, exc - qty);
                if (excess <= 0) continue;

                int itemDebtReduction = Math.min(excess, totalDebtReduction);
                if (itemDebtReduction <= 0) continue;

                Inventory inv = item.getInventory();
                String note = "Trả vỏ trừ nợ " + po.getOrderCode();
                if (inv != null && inv.getContainerType() != null) {
                    note += " · " + inv.getContainerType().trim();
                }

                supplierCylinderTransactionRepository.save(SupplierCylinderTransaction.builder()
                        .supplier(supplier)
                        .transactionType(SupplierCylinderTransactionType.RETURN)
                        .quantityChange(-itemDebtReduction)
                        .balanceAfter(runningOwedBalance)
                        .purchaseOrder(po)
                        .inventory(inv)
                        .notes(note)
                        .build());
            }
        }

        if (supplier != null && (totalOwedToSupplier > 0 || totalDebtReduction > 0)) {
            supplier.setOwedEmptyQty(runningOwedBalance);
            supplierRepository.save(supplier);
            log.info("Công nợ vỏ NCC {}: nợ mới +{}, trừ nợ -{}, số dư {}",
                    supplier.getName(), totalOwedToSupplier, totalDebtReduction, runningOwedBalance);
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

            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .gasTypeName(gasTypeName)
                    .inventory(inventory)
                    .quantity(qty)
                    .emptyExchangedQty(exchanged)
                    .emptyOwedQty(owed)
                    .unitPrice(itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : 0.0)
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
}
