package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.EmptyShellPurchaseRequest;
import poly.duantn.dto.EmptyShellPurchaseResponse;
import poly.duantn.entity.EmptyShellPurchase;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.SupplierInvoiceItem;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.EmptyShellPurchaseRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.EmptyShellPurchaseService;
import poly.duantn.service.InventoryService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.Function;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Nghiệp vụ mua vỏ bình rỗng:
 * <ol>
 *   <li>Validate dữ liệu phiếu mua (số lượng, đơn giá, số tiền trả trước).</li>
 *   <li>Cộng tồn vỏ rỗng qua {@link InventoryService} (ledger emptyShell=true, idempotency theo mã phiếu).</li>
 *   <li>Nếu còn nợ nhà cung cấp: tự sinh {@link SupplierInvoice} trạng thái RECORDED
 *       cho phần còn nợ, gắn {@code emptyShellPurchase} để theo dõi công nợ phải trả
 *       và tránh tính trùng chi phí trong báo cáo tài chính.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmptyShellPurchaseServiceImpl implements EmptyShellPurchaseService {

    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final EmptyShellPurchaseRepository purchaseRepository;
    private final SupplierInvoiceRepository invoiceRepository;
    private final InventoryRepository inventoryRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;

    @Override
    @Transactional
    public EmptyShellPurchaseResponse create(EmptyShellPurchaseRequest request, String username) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu phiếu mua vỏ không hợp lệ");
        }
        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new BadRequestException("Số lượng vỏ mua phải lớn hơn 0");
        }
        if (request.getUnitPrice() == null || request.getUnitPrice() < 0) {
            throw new BadRequestException("Đơn giá vỏ không được âm");
        }

        Inventory inventory = resolveInventory(request);
        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Nhà cung cấp", "id", request.getSupplierId()));
        }

        int quantity = request.getQuantity();
        double unitPrice = round(request.getUnitPrice());
        double totalAmount = round(quantity * unitPrice);
        double paidAmount = request.getPaidAmount() != null ? round(request.getPaidAmount()) : 0.0;
        if (paidAmount < 0) {
            throw new BadRequestException("Số tiền đã trả không được âm");
        }
        if (paidAmount > totalAmount + 0.01) {
            throw new BadRequestException(String.format(
                    "Số tiền đã trả (%,.0f) không được vượt quá thành tiền (%,.0f)",
                    paidAmount, totalAmount));
        }
        double remainingDebt = round(Math.max(0.0, totalAmount - paidAmount));
        if (remainingDebt > 0 && supplier == null) {
            throw new BadRequestException("Còn công nợ nhà cung cấp, vui lòng chọn nhà cung cấp bán vỏ");
        }

        LocalDate purchaseDate = request.getPurchaseDate() != null
                ? request.getPurchaseDate() : LocalDate.now();
        String note = trimToNull(request.getNote());
        User createdBy = resolveUser(username);

        String code = generateCode(purchaseDate);
        EmptyShellPurchase purchase = EmptyShellPurchase.builder()
                .code(code)
                .supplier(supplier)
                .inventory(inventory)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .totalAmount(totalAmount)
                .purchaseDate(purchaseDate)
                .paidAmount(paidAmount)
                .note(note)
                .createdBy(createdBy)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        EmptyShellPurchase savedPurchase = purchaseRepository.save(purchase);

        // Cộng tồn vỏ rỗng qua ledger chuẩn (idempotent theo mã phiếu mua)
        String ledgerNote = note != null
                ? "Mua vỏ rỗng " + code + " - " + note
                : "Mua vỏ rỗng " + code;
        inventoryService.increaseEmptyQuantity(
                inventory.getContainerType(),
                quantity,
                InventoryTransactionType.IMPORT,
                InventoryReferenceType.EMPTY_SHELL_PURCHASE,
                code,
                "EMPTY_SHELL_PURCHASE:" + code,
                ledgerNote,
                createdBy != null ? createdBy.getId() : null);

        SupplierInvoice invoice = null;
        if (remainingDebt > 0) {
            invoice = createPayableInvoice(savedPurchase, inventory, supplier, createdBy, remainingDebt, paidAmount);
        }

        log.info("[EmptyShellPurchase] {} - {} vỏ '{}' x {} = {}, đã trả {}, còn nợ {}{}",
                code, quantity, inventory.getContainerType(), unitPrice, totalAmount, paidAmount,
                remainingDebt, invoice != null ? ", hóa đơn NCC " + invoice.getInvoiceNumber() : "");
        return EmptyShellPurchaseResponse.fromEntity(savedPurchase, invoice);
    }

    @Override
    @Transactional
    public EmptyShellPurchaseResponse createFromGoodsReceipt(GoodsReceiptNote goodsReceipt,
                                                             Inventory inventory,
                                                             Supplier supplier,
                                                             int quantity,
                                                             double unitPrice,
                                                             String note,
                                                             User createdBy) {
        if (goodsReceipt == null) {
            throw new BadRequestException("Thiếu phiếu nhận hàng để ghi nhận mua vỏ");
        }
        if (inventory == null) {
            throw new BadRequestException("Thiếu loại bình để ghi nhận mua vỏ");
        }
        if (supplier == null) {
            throw new BadRequestException("Thiếu nhà cung cấp để ghi nhận mua vỏ");
        }
        if (quantity <= 0) {
            throw new BadRequestException("Số lượng vỏ mua phải lớn hơn 0");
        }
        double roundedUnitPrice = round(unitPrice);
        if (roundedUnitPrice < 0) {
            throw new BadRequestException("Đơn giá vỏ không được âm");
        }

        LocalDate purchaseDate = LocalDate.now();
        String code = generateCode(purchaseDate);
        double totalAmount = round(quantity * roundedUnitPrice);
        String trimmedNote = trimToNull(note);
        LocalDateTime now = LocalDateTime.now();

        EmptyShellPurchase purchase = EmptyShellPurchase.builder()
                .code(code)
                .goodsReceipt(goodsReceipt)
                .supplier(supplier)
                .inventory(inventory)
                .quantity(quantity)
                .unitPrice(roundedUnitPrice)
                .totalAmount(totalAmount)
                .purchaseDate(purchaseDate)
                .paidAmount(0.0)
                .note(trimmedNote)
                .createdBy(createdBy)
                .createdAt(now)
                .updatedAt(now)
                .build();
        EmptyShellPurchase savedPurchase = purchaseRepository.save(purchase);

        String ledgerNote = "Mua vỏ rỗng theo GRN " + goodsReceipt.getReceiptCode() + " - " + code;
        if (trimmedNote != null) {
            ledgerNote = ledgerNote + " - " + trimmedNote;
        }
        inventoryService.increaseEmptyQuantity(
                inventory.getContainerType(),
                quantity,
                InventoryTransactionType.IMPORT,
                InventoryReferenceType.EMPTY_SHELL_PURCHASE,
                code,
                "EMPTY_SHELL_PURCHASE:" + code,
                ledgerNote,
                createdBy != null ? createdBy.getId() : null);

        SupplierInvoice invoice = createOrAppendGoodsReceiptInvoice(
                savedPurchase, goodsReceipt, inventory, supplier, createdBy, trimmedNote);

        log.info("[EmptyShellPurchase] {} - mua {} vỏ '{}' @{} từ GRN {}, cộng vào hóa đơn NCC {} ({})",
                code, quantity, inventory.getContainerType(), roundedUnitPrice,
                goodsReceipt.getReceiptCode(),
                invoice.getInvoiceNumber(), invoice.getTotalAmount());
        return EmptyShellPurchaseResponse.fromEntity(savedPurchase, invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmptyShellPurchaseResponse> getAll(LocalDate fromDate, LocalDate toDate, UUID supplierId) {
        List<EmptyShellPurchase> purchases = purchaseRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> fromDate == null
                        || (p.getPurchaseDate() != null && !p.getPurchaseDate().isBefore(fromDate)))
                .filter(p -> toDate == null
                        || (p.getPurchaseDate() != null && !p.getPurchaseDate().isAfter(toDate)))
                .filter(p -> supplierId == null
                        || (p.getSupplier() != null && supplierId.equals(p.getSupplier().getId())))
                .toList();
        if (purchases.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = purchases.stream().map(EmptyShellPurchase::getId).toList();
        Map<UUID, SupplierInvoice> invoiceByPurchase = invoiceRepository.findByEmptyShellPurchaseIdIn(ids).stream()
                .filter(inv -> inv.getEmptyShellPurchase() != null
                        && inv.getEmptyShellPurchase().getId() != null)
                .collect(Collectors.toMap(
                        inv -> inv.getEmptyShellPurchase().getId(),
                        Function.identity(),
                        (first, second) -> first));

        List<UUID> grnIds = purchases.stream()
                .filter(p -> p.getGoodsReceipt() != null && p.getGoodsReceipt().getId() != null)
                .map(p -> p.getGoodsReceipt().getId())
                .distinct()
                .toList();
        Map<UUID, SupplierInvoice> shellInvoiceByGrn = new java.util.HashMap<>();
        if (!grnIds.isEmpty()) {
            invoiceRepository.findByGoodsReceiptIdInAndEmptyShellPurchaseIsNotNull(grnIds).stream()
                    .filter(inv -> inv.getGoodsReceipt() != null && inv.getGoodsReceipt().getId() != null)
                    .filter(inv -> inv.getStatus() == SupplierInvoiceStatus.DRAFT
                            || inv.getStatus() == SupplierInvoiceStatus.RECORDED
                            || inv.getStatus() == SupplierInvoiceStatus.PAID)
                    .sorted(Comparator.comparing(SupplierInvoice::getCreatedAt,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .forEach(inv -> shellInvoiceByGrn.putIfAbsent(inv.getGoodsReceipt().getId(), inv));
        }
        return purchases.stream()
                .map(p -> {
                    SupplierInvoice invoice = invoiceByPurchase.get(p.getId());
                    if (invoice == null && p.getGoodsReceipt() != null) {
                        invoice = shellInvoiceByGrn.get(p.getGoodsReceipt().getId());
                    }
                    return EmptyShellPurchaseResponse.fromEntity(p, invoice);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EmptyShellPurchaseResponse getById(UUID id) {
        EmptyShellPurchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu mua vỏ", "id", id));
        SupplierInvoice invoice = invoiceRepository
                .findFirstByEmptyShellPurchaseIdOrderByCreatedAtDesc(id)
                .orElse(null);
        if (invoice == null && purchase.getGoodsReceipt() != null) {
            invoice = invoiceRepository.findByGoodsReceiptId(purchase.getGoodsReceipt().getId()).stream()
                    .filter(inv -> inv.getEmptyShellPurchase() != null)
                    .filter(inv -> inv.getStatus() == SupplierInvoiceStatus.DRAFT
                            || inv.getStatus() == SupplierInvoiceStatus.RECORDED
                            || inv.getStatus() == SupplierInvoiceStatus.PAID)
                    .min(Comparator.comparing(SupplierInvoice::getCreatedAt,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(null);
        }
        return EmptyShellPurchaseResponse.fromEntity(purchase, invoice);
    }

    /**
     * Cộng dồn dòng mua vỏ vào hóa đơn NCC của GRN.
     * Nếu GRN chưa có hóa đơn tiền mua vỏ thì tạo mới ở trạng thái RECORDED để ghi nhận công nợ phải trả.
     */
    private SupplierInvoice createOrAppendGoodsReceiptInvoice(EmptyShellPurchase purchase,
                                                              GoodsReceiptNote goodsReceipt,
                                                              Inventory inventory,
                                                              Supplier supplier,
                                                              User createdBy,
                                                              String note) {
        LocalDateTime now = LocalDateTime.now();
        SupplierInvoice invoice = invoiceRepository.findByGoodsReceiptId(goodsReceipt.getId()).stream()
                .filter(inv -> inv.getStatus() == SupplierInvoiceStatus.DRAFT
                        || inv.getStatus() == SupplierInvoiceStatus.RECORDED)
                .filter(inv -> inv.getEmptyShellPurchase() != null)
                .min(Comparator.comparing(SupplierInvoice::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        boolean isNew = invoice == null;
        if (isNew) {
            invoice = SupplierInvoice.builder()
                    .invoiceNumber("HD-" + purchase.getCode())
                    .invoiceDate(purchase.getPurchaseDate())
                    .supplier(supplier)
                    .goodsReceipt(goodsReceipt)
                    .emptyShellPurchase(purchase)
                    .status(SupplierInvoiceStatus.RECORDED)
                    .note("Hóa đơn tiền mua vỏ theo phiếu nhận hàng " + goodsReceipt.getReceiptCode())
                    .recordedBy(createdBy)
                    .recordedAt(now)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        }

        SupplierInvoiceItem line = SupplierInvoiceItem.builder()
                .inventory(inventory)
                .description("Mua " + purchase.getQuantity() + " vỏ rỗng "
                        + inventory.getContainerType() + " (GRN " + goodsReceipt.getReceiptCode() + ")")
                .quantity(purchase.getQuantity())
                .unitPrice(purchase.getUnitPrice())
                .vatRate(0.0)
                .note(trimToNull(note))
                .build();
        invoice.addItem(line);
        if (invoice.getEmptyShellPurchase() == null) {
            invoice.setEmptyShellPurchase(purchase);
        }
        invoice.recalculateTotals();
        invoice.setUpdatedAt(now);
        if (isNew) {
            invoice.setCreatedAt(now);
        }
        return invoiceRepository.save(invoice);
    }

    private SupplierInvoice createPayableInvoice(EmptyShellPurchase purchase,
                                                 Inventory inventory,
                                                 Supplier supplier,
                                                 User createdBy,
                                                 double remainingDebt,
                                                 double paidAmount) {
        SupplierInvoice invoice = SupplierInvoice.builder()
                .invoiceNumber(purchase.getCode())
                .invoiceDate(purchase.getPurchaseDate())
                .supplier(supplier)
                .emptyShellPurchase(purchase)
                .status(SupplierInvoiceStatus.RECORDED)
                .note(String.format(
                        "Công nợ phiếu mua vỏ %s - tổng %,.0f, đã trả %,.0f, còn nợ %,.0f",
                        purchase.getCode(), purchase.getTotalAmount(), paidAmount, remainingDebt))
                .recordedBy(createdBy)
                .recordedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        SupplierInvoiceItem line = SupplierInvoiceItem.builder()
                .inventory(inventory)
                .description("Mua " + purchase.getQuantity() + " vỏ rỗng "
                        + inventory.getContainerType())
                .quantity(1)
                .unitPrice(remainingDebt)
                .vatRate(0.0)
                .note(String.format("Đơn giá %,.0f/vỏ, đã trả trước %,.0f",
                        purchase.getUnitPrice(), paidAmount))
                .build();
        invoice.addItem(line);
        invoice.recalculateTotals();
        return invoiceRepository.save(invoice);
    }

    private Inventory resolveInventory(EmptyShellPurchaseRequest request) {
        Inventory inventory;
        if (request.getInventoryId() != null) {
            inventory = inventoryRepository.findById(request.getInventoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Loại bình", "id", request.getInventoryId()));
            if (request.getContainerType() != null
                    && !request.getContainerType().isBlank()
                    && !request.getContainerType().trim().equals(inventory.getContainerType())) {
                throw new BadRequestException("Loại bình không khớp với tồn kho đã chọn");
            }
        } else if (request.getContainerType() != null && !request.getContainerType().isBlank()) {
            inventory = inventoryRepository.findByContainerType(request.getContainerType().trim())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Loại bình", "containerType", request.getContainerType().trim()));
        } else {
            throw new BadRequestException("Vui lòng chọn loại bình vỏ cần mua");
        }
        return inventory;
    }

    private String generateCode(LocalDate purchaseDate) {
        String base = "PMV-" + purchaseDate.format(CODE_DATE) + "-";
        for (int attempt = 0; attempt < 10; attempt++) {
            String suffix = UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 6).toUpperCase();
            String candidate = base + suffix;
            if (!purchaseRepository.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new BadRequestException("Không sinh được mã phiếu mua vỏ, vui lòng thử lại");
    }

    private User resolveUser(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return userRepository.findByUsername(username).orElse(null);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
