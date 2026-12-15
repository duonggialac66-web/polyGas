package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.SupplierInvoiceReconciliationResponse;
import poly.duantn.dto.SupplierInvoiceRequest;
import poly.duantn.entity.GoodsReceiptItem;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.SupplierInvoiceItem;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.GoodsReceiptNoteRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.SupplierInvoiceService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 5 - P5-2: Hóa đơn NCC + VAT + công nợ phải trả.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierInvoiceServiceImpl implements SupplierInvoiceService {

    private final SupplierInvoiceRepository invoiceRepository;
    private final GoodsReceiptNoteRepository goodsReceiptRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public SupplierInvoice create(SupplierInvoiceRequest request, String username) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu hóa đơn không hợp lệ");
        }
        String invoiceNumber = trimToNull(request.getInvoiceNumber());
        if (invoiceNumber == null) {
            throw new BadRequestException("Vui lòng nhập số hóa đơn");
        }
        if (request.getInvoiceDate() == null) {
            throw new BadRequestException("Vui lòng chọn ngày hóa đơn");
        }
        double defaultVatRate = request.getVatRate() != null ? request.getVatRate() : 0.0;
        if (defaultVatRate < 0) {
            throw new BadRequestException("Thuế suất không được âm");
        }

        GoodsReceiptNote goodsReceipt = null;
        Supplier supplier;
        List<SupplierInvoiceItem> lines = new ArrayList<>();

        if (request.getGoodsReceiptId() != null) {
            goodsReceipt = goodsReceiptRepository.findById(request.getGoodsReceiptId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Phiếu nhận hàng", "id", request.getGoodsReceiptId()));
            if (goodsReceipt.getStatus() != GoodsReceiptStatus.CONFIRMED) {
                throw new BadRequestException(
                        "Chỉ tạo hóa đơn từ phiếu nhận hàng đã xác nhận (CONFIRMED)");
            }
            supplier = goodsReceipt.getSupplier();
            if (request.getSupplierId() != null && supplier != null
                    && !request.getSupplierId().equals(supplier.getId())) {
                throw new BadRequestException("Nhà cung cấp không khớp với phiếu nhận hàng");
            }
            lines = buildLinesFromGoodsReceipt(goodsReceipt, request, defaultVatRate);
        } else {
            if (request.getSupplierId() == null) {
                throw new BadRequestException("Vui lòng chọn nhà cung cấp");
            }
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Nhà cung cấp", "id", request.getSupplierId()));
            lines = buildManualLines(request, defaultVatRate);
        }

        if (supplier == null) {
            throw new BadRequestException("Hóa đơn phải có nhà cung cấp");
        }
        if (lines.isEmpty()) {
            throw new BadRequestException("Hóa đơn phải có ít nhất một dòng hàng");
        }
        if (invoiceRepository.existsBySupplierIdAndInvoiceNumber(supplier.getId(), invoiceNumber)) {
            throw new BadRequestException(String.format(
                    "Số hóa đơn '%s' đã tồn tại cho nhà cung cấp %s",
                    invoiceNumber, supplier.getName()));
        }

        SupplierInvoice invoice = SupplierInvoice.builder()
                .invoiceNumber(invoiceNumber)
                .invoiceDate(request.getInvoiceDate())
                .supplier(supplier)
                .goodsReceipt(goodsReceipt)
                .status(SupplierInvoiceStatus.DRAFT)
                .note(trimToNull(request.getNote()))
                .build();
        lines.forEach(invoice::addItem);
        invoice.recalculateTotals();

        SupplierInvoice saved = invoiceRepository.save(invoice);
        log.info("[Invoice] Tạo hóa đơn {} của NCC {}{} - tổng {} (VAT {})",
                invoiceNumber, supplier.getName(),
                goodsReceipt != null ? " từ " + goodsReceipt.getReceiptCode() : "",
                saved.getTotalAmount(), saved.getVatAmount());
        return saved;
    }

    private List<SupplierInvoiceItem> buildLinesFromGoodsReceipt(GoodsReceiptNote goodsReceipt,
                                                                 SupplierInvoiceRequest request,
                                                                 double defaultVatRate) {
        List<SupplierInvoiceItem> lines = new ArrayList<>();
        if (request.getItems() == null || request.getItems().isEmpty()) {
            for (GoodsReceiptItem grnItem : goodsReceipt.getItems()) {
                int quantity = grnItem.getGoodQuantity() != null ? grnItem.getGoodQuantity() : 0;
                if (quantity <= 0) {
                    continue;
                }
                lines.add(SupplierInvoiceItem.builder()
                        .inventory(grnItem.getInventory())
                        .description(grnItem.getInventory() != null
                                ? grnItem.getInventory().getContainerType() : null)
                        .quantity(quantity)
                        .unitPrice(grnItem.getUnitPrice() != null ? grnItem.getUnitPrice() : 0.0)
                        .vatRate(defaultVatRate)
                        .build());
            }
            return lines;
        }

        Map<UUID, GoodsReceiptItem> byId = new HashMap<>();
        Map<UUID, GoodsReceiptItem> byInventory = new HashMap<>();
        for (GoodsReceiptItem item : goodsReceipt.getItems()) {
            if (item.getId() != null) {
                byId.put(item.getId(), item);
            }
            if (item.getInventory() != null) {
                byInventory.put(item.getInventory().getId(), item);
            }
        }

        for (SupplierInvoiceRequest.Item requested : request.getItems()) {
            GoodsReceiptItem grnItem = requested.getGoodsReceiptItemId() != null
                    ? byId.get(requested.getGoodsReceiptItemId())
                    : requested.getInventoryId() != null ? byInventory.get(requested.getInventoryId()) : null;
            if ((requested.getGoodsReceiptItemId() != null || requested.getInventoryId() != null)
                    && grnItem == null) {
                throw new BadRequestException("Dòng hàng không thuộc phiếu nhận hàng đã chọn");
            }
            if (grnItem == null) {
                // Dòng nhập tay (phí, chiết khấu...) không gắn với GRN.
                lines.add(SupplierInvoiceItem.builder()
                        .description(trimToNull(requested.getDescription()))
                        .quantity(requested.getQuantity())
                        .unitPrice(requested.getUnitPrice() != null ? requested.getUnitPrice() : 0.0)
                        .vatRate(requested.getVatRate() != null ? requested.getVatRate() : defaultVatRate)
                        .note(trimToNull(requested.getNote()))
                        .build());
                continue;
            }

            int goodQuantity = grnItem.getGoodQuantity() != null ? grnItem.getGoodQuantity() : 0;
            int quantity = requested.getQuantity();
            if (quantity > goodQuantity) {
                throw new BadRequestException(String.format(
                        "Số lượng hóa đơn (%d) vượt quá hàng tốt thực nhận (%d) của %s",
                        quantity, goodQuantity,
                        grnItem.getInventory() != null ? grnItem.getInventory().getContainerType() : "dòng GRN"));
            }
            double unitPrice = requested.getUnitPrice() != null
                    ? requested.getUnitPrice()
                    : (grnItem.getUnitPrice() != null ? grnItem.getUnitPrice() : 0.0);

            lines.add(SupplierInvoiceItem.builder()
                    .inventory(grnItem.getInventory())
                    .description(requested.getDescription() != null ? trimToNull(requested.getDescription())
                            : grnItem.getInventory() != null ? grnItem.getInventory().getContainerType() : null)
                    .quantity(quantity)
                    .unitPrice(unitPrice)
                    .vatRate(requested.getVatRate() != null ? requested.getVatRate() : defaultVatRate)
                    .note(trimToNull(requested.getNote()))
                    .build());
        }
        return lines;
    }

    private List<SupplierInvoiceItem> buildManualLines(SupplierInvoiceRequest request, double defaultVatRate) {
        List<SupplierInvoiceItem> lines = new ArrayList<>();
        if (request.getItems() == null) {
            return lines;
        }
        for (SupplierInvoiceRequest.Item requested : request.getItems()) {
            Inventory inventory = null;
            if (requested.getInventoryId() != null) {
                inventory = inventoryRepository.findById(requested.getInventoryId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Loại bình", "id", requested.getInventoryId()));
            }
            lines.add(SupplierInvoiceItem.builder()
                    .inventory(inventory)
                    .description(requested.getDescription() != null ? trimToNull(requested.getDescription())
                            : inventory != null ? inventory.getContainerType() : null)
                    .quantity(requested.getQuantity())
                    .unitPrice(requested.getUnitPrice() != null ? requested.getUnitPrice() : 0.0)
                    .vatRate(requested.getVatRate() != null ? requested.getVatRate() : defaultVatRate)
                    .note(trimToNull(requested.getNote()))
                    .build());
        }
        return lines;
    }

    @Override
    @Transactional
    public SupplierInvoice record(UUID invoiceId, String username) {
        SupplierInvoice invoice = getById(invoiceId);
        if (invoice.getStatus() == SupplierInvoiceStatus.RECORDED) {
            log.info("[Invoice] Hóa đơn {} đã RECORDED trước đó", invoice.getInvoiceNumber());
            return invoice;
        }
        if (!invoice.getStatus().canTransitionTo(SupplierInvoiceStatus.RECORDED)) {
            throw new BadRequestException("Không thể ghi nhận hóa đơn ở trạng thái "
                    + invoice.getStatus().getLabel());
        }
        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {
            throw new BadRequestException("Hóa đơn phải có ít nhất một dòng hàng");
        }

        SupplierInvoiceReconciliationResponse reconciliation = reconcile(invoiceId);
        if (!reconciliation.isMatched() && (invoice.getNote() == null || invoice.getNote().isBlank())) {
            throw new BadRequestException(String.format(
                    "Hóa đơn lệch %,.0f so với phiếu nhận hàng. Vui lòng ghi chú lý do chênh lệch",
                    reconciliation.getDifference()));
        }

        invoice.setStatus(SupplierInvoiceStatus.RECORDED);
        invoice.setRecordedBy(resolveUser(username));
        invoice.setRecordedAt(LocalDateTime.now());
        invoice.setUpdatedAt(LocalDateTime.now());
        SupplierInvoice saved = invoiceRepository.save(invoice);
        log.info("[Invoice] Ghi nhận hóa đơn {} vào công nợ phải trả: {}",
                saved.getInvoiceNumber(), saved.getTotalAmount());
        return saved;
    }

    @Override
    @Transactional
    public SupplierInvoice markPaid(UUID invoiceId, String username) {
        SupplierInvoice invoice = getById(invoiceId);
        if (invoice.getStatus() == SupplierInvoiceStatus.PAID) {
            return invoice;
        }
        if (!invoice.getStatus().canTransitionTo(SupplierInvoiceStatus.PAID)) {
            throw new BadRequestException("Chỉ hóa đơn đã ghi nhận mới được đánh dấu thanh toán");
        }
        invoice.setStatus(SupplierInvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now());
        invoice.setUpdatedAt(LocalDateTime.now());
        SupplierInvoice saved = invoiceRepository.save(invoice);
        log.info("[Invoice] Đã thanh toán hóa đơn {} ({})",
                saved.getInvoiceNumber(), saved.getTotalAmount());
        return saved;
    }

    @Override
    @Transactional
    public SupplierInvoice cancel(UUID invoiceId, String reason, String username) {
        SupplierInvoice invoice = getById(invoiceId);
        if (invoice.getStatus() == SupplierInvoiceStatus.CANCELLED) {
            return invoice;
        }
        if (invoice.getStatus() == SupplierInvoiceStatus.PAID) {
            throw new BadRequestException("Không thể hủy hóa đơn đã thanh toán");
        }
        String trimmedReason = trimToNull(reason);
        if (trimmedReason == null) {
            throw new BadRequestException("Phải có lý do khi hủy hóa đơn");
        }
        invoice.setStatus(SupplierInvoiceStatus.CANCELLED);
        invoice.setNote(invoice.getNote() != null
                ? invoice.getNote() + " | HỦY: " + trimmedReason
                : "HỦY: " + trimmedReason);
        invoice.setUpdatedAt(LocalDateTime.now());
        SupplierInvoice saved = invoiceRepository.save(invoice);
        log.info("[Invoice] Hủy hóa đơn {}: {}", saved.getInvoiceNumber(), trimmedReason);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierInvoice getById(UUID invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Hóa đơn NCC", "id", invoiceId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierInvoice> getAll(SupplierInvoiceStatus status,
                                        UUID supplierId,
                                        UUID goodsReceiptId,
                                        LocalDate fromDate,
                                        LocalDate toDate) {
        return invoiceRepository.findAll().stream()
                .filter(invoice -> status == null || invoice.getStatus() == status)
                .filter(invoice -> supplierId == null
                        || (invoice.getSupplier() != null && supplierId.equals(invoice.getSupplier().getId())))
                .filter(invoice -> goodsReceiptId == null
                        || (invoice.getGoodsReceipt() != null
                        && goodsReceiptId.equals(invoice.getGoodsReceipt().getId())))
                .filter(invoice -> fromDate == null
                        || (invoice.getInvoiceDate() != null && !invoice.getInvoiceDate().isBefore(fromDate)))
                .filter(invoice -> toDate == null
                        || (invoice.getInvoiceDate() != null && !invoice.getInvoiceDate().isAfter(toDate)))
                .sorted(Comparator.comparing(SupplierInvoice::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierInvoice> getPayables(UUID supplierId) {
        return supplierId != null
                ? invoiceRepository.findBySupplierIdAndStatus(supplierId, SupplierInvoiceStatus.RECORDED)
                : invoiceRepository.findByStatus(SupplierInvoiceStatus.RECORDED);
    }

    @Override
    @Transactional(readOnly = true)
    public double getPayableTotal(UUID supplierId) {
        return getPayables(supplierId).stream()
                .mapToDouble(invoice -> invoice.getTotalAmount() != null ? invoice.getTotalAmount() : 0.0)
                .sum();
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierInvoiceReconciliationResponse reconcile(UUID invoiceId) {
        SupplierInvoice invoice = getById(invoiceId);
        GoodsReceiptNote goodsReceipt = invoice.getGoodsReceipt();
        if (goodsReceipt == null) {
            return SupplierInvoiceReconciliationResponse.builder()
                    .invoiceId(invoice.getId())
                    .invoiceAmount(invoice.getSubtotal())
                    .goodsReceiptAmount(0.0)
                    .difference(invoice.getSubtotal())
                    .matched(true)
                    .message("Hóa đơn không gắn phiếu nhận hàng, bỏ qua đối chiếu")
                    .build();
        }

        Map<UUID, GoodsReceiptItem> grnByInventory = new HashMap<>();
        if (goodsReceipt.getItems() != null) {
            for (GoodsReceiptItem item : goodsReceipt.getItems()) {
                if (item.getInventory() != null && item.getInventory().getId() != null) {
                    grnByInventory.putIfAbsent(item.getInventory().getId(), item);
                }
            }
        }

        double grnAmount = 0.0;
        if (invoice.getItems() != null) {
            for (SupplierInvoiceItem line : invoice.getItems()) {
                if (line.getInventory() == null || line.getInventory().getId() == null) {
                    continue;
                }
                GoodsReceiptItem grnItem = grnByInventory.get(line.getInventory().getId());
                if (grnItem == null) {
                    continue;
                }
                double unitPrice = grnItem.getUnitPrice() != null ? grnItem.getUnitPrice() : 0.0;
                int quantity = line.getQuantity() != null ? line.getQuantity() : 0;
                grnAmount += quantity * unitPrice;
            }
        }

        double invoiceAmount = invoice.getSubtotal() != null ? invoice.getSubtotal() : 0.0;
        double difference = round(invoiceAmount - grnAmount);
        boolean matched = Math.abs(difference) < 0.01;

        return SupplierInvoiceReconciliationResponse.builder()
                .invoiceId(invoice.getId())
                .goodsReceiptId(goodsReceipt.getId())
                .goodsReceiptCode(goodsReceipt.getReceiptCode())
                .goodsReceiptAmount(round(grnAmount))
                .invoiceAmount(invoiceAmount)
                .difference(difference)
                .matched(matched)
                .message(matched
                        ? "Hóa đơn khớp phiếu nhận hàng"
                        : String.format("Hóa đơn lệch %,.0f so với phiếu nhận hàng", difference))
                .build();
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
