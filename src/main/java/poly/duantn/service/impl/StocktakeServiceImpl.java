package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.StocktakeItemRequest;
import poly.duantn.dto.StocktakeRequest;
import poly.duantn.dto.StocktakeResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Stocktake;
import poly.duantn.entity.StocktakeItem;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;
import poly.duantn.entity.enums.StocktakeStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.StocktakeRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DocumentChangeLogService;
import poly.duantn.service.StockTransactionService;
import poly.duantn.service.StocktakeService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StocktakeServiceImpl implements StocktakeService {

    private static final String DOC_TYPE_STOCKTAKE = "STOCKTAKE";

    private final StocktakeRepository stocktakeRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final DocumentChangeLogService documentChangeLogService;
    private final StockTransactionService stockTransactionService;

    @Override
    public List<StocktakeResponse> getAllStocktakes(
            StocktakeStatus status,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    ) {
        List<Stocktake> list;
        if (status != null) {
            list = stocktakeRepository.findByStatusOrderByStocktakeDateDescCreatedAtDesc(status);
        } else if (fromDate != null && toDate != null) {
            list = stocktakeRepository.findByStocktakeDateBetweenOrderByStocktakeDateDescCreatedAtDesc(fromDate, toDate);
        } else {
            list = stocktakeRepository.findAllByOrderByStocktakeDateDescCreatedAtDesc();
        }

        if (fromDate != null) {
            list = list.stream()
                    .filter(s -> s.getStocktakeDate() != null && !s.getStocktakeDate().isBefore(fromDate))
                    .collect(Collectors.toList());
        }
        if (toDate != null) {
            list = list.stream()
                    .filter(s -> s.getStocktakeDate() != null && !s.getStocktakeDate().isAfter(toDate))
                    .collect(Collectors.toList());
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            list = list.stream()
                    .filter(s -> (s.getStocktakeCode() != null && s.getStocktakeCode().toLowerCase().contains(kw))
                            || (s.getNotes() != null && s.getNotes().toLowerCase().contains(kw))
                            || (s.getCreatedBy() != null && s.getCreatedBy().getName() != null
                                && s.getCreatedBy().getName().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        return list.stream()
                .map(StocktakeResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public StocktakeResponse getStocktakeById(UUID id) {
        Stocktake stocktake = findStocktakeOrThrow(id);
        return StocktakeResponse.fromEntity(stocktake);
    }

    @Override
    @Transactional
    public StocktakeResponse createStocktake(StocktakeRequest request, String currentUsername) {
        User creator = resolveActor(request.getCreatedById(), currentUsername, null);

        if (request.getStatus() == StocktakeStatus.CANCELLED) {
            throw new BadRequestException("Không thể tạo mới phiếu kiểm kê ở trạng thái Đã hủy");
        }

        String code = resolveStocktakeCode(request.getStocktakeCode());
        StocktakeStatus initialStatus = request.getStatus() != null ? request.getStatus() : StocktakeStatus.DRAFT;

        Stocktake stocktake = Stocktake.builder()
                .stocktakeCode(code)
                .createdBy(creator)
                .stocktakeDate(request.getStocktakeDate() != null ? request.getStocktakeDate() : LocalDate.now())
                .status(initialStatus)
                .notes(request.getNotes())
                .build();

        buildItems(stocktake, request.getItems(), Collections.emptyMap());

        Stocktake saved = stocktakeRepository.save(stocktake);

        if (initialStatus == StocktakeStatus.COMPLETED) {
            applyInventoryAdjustment(saved);
        }

        StocktakeResponse response = StocktakeResponse.fromEntity(saved);
        String reason = (request.getReason() != null && !request.getReason().isBlank())
                ? request.getReason().trim()
                : "Tạo mới phiếu kiểm kê kho";
        documentChangeLogService.logChange(
                creator,
                DOC_TYPE_STOCKTAKE,
                saved.getId(),
                saved.getStocktakeCode(),
                "CREATE",
                reason,
                null,
                response
        );

        log.info("Đã tạo phiếu kiểm kê {} bởi {}", saved.getStocktakeCode(), creator.getUsername());
        return response;
    }

    @Override
    @Transactional
    public StocktakeResponse updateStocktake(UUID id, StocktakeRequest request, String currentUsername) {
        Stocktake stocktake = findStocktakeOrThrow(id);
        if (stocktake.getStatus() != null && stocktake.getStatus().isTerminal()) {
            throw new BadRequestException(
                    "Phiếu kiểm kê đang ở trạng thái '" + stocktake.getStatus().getLabel() + "', không thể chỉnh sửa"
            );
        }

        StocktakeResponse oldSnapshot = StocktakeResponse.fromEntity(stocktake);
        User actor = resolveActor(request.getCreatedById(), currentUsername, stocktake.getCreatedBy());

        if (request.getStocktakeCode() != null && !request.getStocktakeCode().isBlank()) {
            String newCode = request.getStocktakeCode().trim();
            if (!newCode.equalsIgnoreCase(stocktake.getStocktakeCode())
                    && stocktakeRepository.existsByStocktakeCode(newCode)) {
                throw new BadRequestException("Mã phiếu kiểm kê '" + newCode + "' đã tồn tại");
            }
            stocktake.setStocktakeCode(newCode);
        }

        if (request.getStocktakeDate() != null) {
            stocktake.setStocktakeDate(request.getStocktakeDate());
        }
        if (request.getNotes() != null) {
            stocktake.setNotes(request.getNotes());
        }

        // Giữ lại số tồn hệ thống đã snapshot trước đó cho các loại bình đã có trong phiếu
        Map<UUID, StocktakeItem> existingByInventory = new HashMap<>();
        if (stocktake.getItems() != null) {
            for (StocktakeItem existing : stocktake.getItems()) {
                if (existing.getInventory() != null) {
                    existingByInventory.put(existing.getInventory().getId(), existing);
                }
            }
        }

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            stocktake.getItems().clear();
            buildItems(stocktake, request.getItems(), existingByInventory);
        }

        StocktakeStatus targetStatus = request.getStatus();
        if (targetStatus == StocktakeStatus.CANCELLED) {
            if (request.getReason() == null || request.getReason().isBlank()) {
                throw new BadRequestException("Vui lòng nhập lý do khi hủy phiếu kiểm kê");
            }
            stocktake.setStatus(StocktakeStatus.CANCELLED);
        } else if (targetStatus != null) {
            stocktake.setStatus(targetStatus);
        }

        Stocktake saved = stocktakeRepository.save(stocktake);
        if (saved.getStatus() == StocktakeStatus.COMPLETED) {
            applyInventoryAdjustment(saved);
        }

        StocktakeResponse newSnapshot = StocktakeResponse.fromEntity(saved);
        String action = saved.getStatus() == StocktakeStatus.CANCELLED
                ? "CANCEL"
                : (saved.getStatus() == StocktakeStatus.COMPLETED ? "COMPLETE" : "UPDATE");
        String reason = (request.getReason() != null && !request.getReason().isBlank())
                ? request.getReason().trim()
                : "Cập nhật thông tin phiếu kiểm kê kho";

        documentChangeLogService.logChange(
                actor,
                DOC_TYPE_STOCKTAKE,
                saved.getId(),
                saved.getStocktakeCode(),
                action,
                reason,
                oldSnapshot,
                newSnapshot
        );

        log.info("Đã cập nhật phiếu kiểm kê {} (action={})", saved.getStocktakeCode(), action);
        return newSnapshot;
    }

    @Override
    @Transactional
    public StocktakeResponse completeStocktake(UUID id, String reason, String currentUsername) {
        Stocktake stocktake = findStocktakeOrThrow(id);
        if (stocktake.getStatus() != null && stocktake.getStatus().isTerminal()) {
            throw new BadRequestException(
                    "Phiếu kiểm kê đang ở trạng thái '" + stocktake.getStatus().getLabel() + "', không thể hoàn thành"
            );
        }
        if (stocktake.getItems() == null || stocktake.getItems().isEmpty()) {
            throw new BadRequestException("Phiếu kiểm kê chưa có dòng chi tiết nào để chốt số liệu");
        }

        StocktakeResponse oldSnapshot = StocktakeResponse.fromEntity(stocktake);
        User actor = resolveActor(null, currentUsername, stocktake.getCreatedBy());

        stocktake.setStatus(StocktakeStatus.COMPLETED);
        Stocktake saved = stocktakeRepository.save(stocktake);
        applyInventoryAdjustment(saved);

        StocktakeResponse newSnapshot = StocktakeResponse.fromEntity(saved);
        String logReason = (reason != null && !reason.isBlank())
                ? reason.trim()
                : "Chốt hoàn thành phiếu kiểm kê và cân bằng tồn kho thực tế";

        documentChangeLogService.logChange(
                actor,
                DOC_TYPE_STOCKTAKE,
                saved.getId(),
                saved.getStocktakeCode(),
                "COMPLETE",
                logReason,
                oldSnapshot,
                newSnapshot
        );

        log.info("Đã hoàn thành phiếu kiểm kê {}", saved.getStocktakeCode());
        return newSnapshot;
    }

    @Override
    @Transactional
    public StocktakeResponse cancelStocktake(UUID id, String reason, String currentUsername) {
        Stocktake stocktake = findStocktakeOrThrow(id);
        if (stocktake.getStatus() != null && stocktake.getStatus().isTerminal()) {
            throw new BadRequestException(
                    "Phiếu kiểm kê đang ở trạng thái '" + stocktake.getStatus().getLabel() + "', không thể hủy"
            );
        }
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Vui lòng nhập lý do hủy phiếu kiểm kê");
        }

        StocktakeResponse oldSnapshot = StocktakeResponse.fromEntity(stocktake);
        User actor = resolveActor(null, currentUsername, stocktake.getCreatedBy());

        stocktake.setStatus(StocktakeStatus.CANCELLED);
        Stocktake saved = stocktakeRepository.save(stocktake);
        StocktakeResponse newSnapshot = StocktakeResponse.fromEntity(saved);

        documentChangeLogService.logChange(
                actor,
                DOC_TYPE_STOCKTAKE,
                saved.getId(),
                saved.getStocktakeCode(),
                "CANCEL",
                reason.trim(),
                oldSnapshot,
                newSnapshot
        );

        log.info("Đã hủy phiếu kiểm kê {}", saved.getStocktakeCode());
        return newSnapshot;
    }

    @Override
    @Transactional
    public void deleteStocktake(UUID id, String reason, String currentUsername) {
        Stocktake stocktake = findStocktakeOrThrow(id);
        if (stocktake.getStatus() == StocktakeStatus.COMPLETED) {
            throw new BadRequestException("Không thể xóa phiếu kiểm kê đã hoàn thành");
        }

        StocktakeResponse oldSnapshot = StocktakeResponse.fromEntity(stocktake);
        User actor = resolveActor(null, currentUsername, stocktake.getCreatedBy());
        String logReason = (reason != null && !reason.isBlank())
                ? reason.trim()
                : "Xóa phiếu kiểm kê ở trạng thái " + (stocktake.getStatus() != null ? stocktake.getStatus().getLabel() : "N/A");

        documentChangeLogService.logChange(
                actor,
                DOC_TYPE_STOCKTAKE,
                stocktake.getId(),
                stocktake.getStocktakeCode(),
                "DELETE",
                logReason,
                oldSnapshot,
                null
        );

        stocktakeRepository.delete(stocktake);
        log.info("Đã xóa phiếu kiểm kê {}", stocktake.getStocktakeCode());
    }

    private void buildItems(
            Stocktake stocktake,
            List<StocktakeItemRequest> itemRequests,
            Map<UUID, StocktakeItem> existingByInventory
    ) {
        Set<UUID> seenInventories = new HashSet<>();
        for (StocktakeItemRequest reqItem : itemRequests) {
            if (!seenInventories.add(reqItem.getInventoryId())) {
                throw new BadRequestException("Không được chọn trùng loại bình gas trong cùng một phiếu kiểm kê");
            }
        }

        for (StocktakeItemRequest reqItem : itemRequests) {
            Inventory inventory = inventoryRepository.findById(reqItem.getInventoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", reqItem.getInventoryId()));

            StocktakeItem previousItem = existingByInventory.get(inventory.getId());
            int sysFull = previousItem != null && previousItem.getSystemFullQty() != null
                    ? previousItem.getSystemFullQty()
                    : (inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0);
            int sysEmpty = previousItem != null && previousItem.getSystemEmptyQty() != null
                    ? previousItem.getSystemEmptyQty()
                    : (inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0);

            StocktakeItem item = StocktakeItem.builder()
                    .inventory(inventory)
                    .systemFullQty(sysFull)
                    .actualFullQty(reqItem.getActualFullQty())
                    .systemEmptyQty(sysEmpty)
                    .actualEmptyQty(reqItem.getActualEmptyQty())
                    .notes(reqItem.getNotes())
                    .build();
            item.calculateDifferences();
            stocktake.addItem(item);
        }
    }

    private void applyInventoryAdjustment(Stocktake stocktake) {
        if (stocktake.getItems() == null) {
            return;
        }
        for (StocktakeItem item : stocktake.getItems()) {
            Inventory inv = item.getInventory();
            if (inv != null) {
                int fullBefore = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
                int emptyBefore = inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0;
                int fullAfter = item.getActualFullQty() != null ? item.getActualFullQty() : 0;
                int emptyAfter = item.getActualEmptyQty() != null ? item.getActualEmptyQty() : 0;

                inv.setFullQuantity(fullAfter);
                inv.setEmptyQuantity(emptyAfter);
                inventoryRepository.save(inv);

                // Nhật ký kho: chênh lệch kiểm kê được ghi riêng cho từng chiều
                String code = stocktake.getStocktakeCode();
                if (fullAfter != fullBefore) {
                    stockTransactionService.recordChange(inv, StockTransactionType.STOCKTAKE, StockQuantityType.FULL,
                            fullBefore, fullAfter, code, "Chốt kiểm kê " + code);
                }
                if (emptyAfter != emptyBefore) {
                    stockTransactionService.recordChange(inv, StockTransactionType.STOCKTAKE, StockQuantityType.EMPTY,
                            emptyBefore, emptyAfter, code, "Chốt kiểm kê " + code);
                }
            }
        }
    }

    private Stocktake findStocktakeOrThrow(UUID id) {
        return stocktakeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu kiểm kê", "id", id));
    }

    private User resolveActor(UUID requestedUserId, String currentUsername, User fallbackUser) {
        if (requestedUserId != null) {
            return userRepository.findById(requestedUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", requestedUserId));
        }
        if (currentUsername != null && !currentUsername.isBlank()) {
            Optional<User> current = userRepository.findByUsername(currentUsername.trim());
            if (current.isPresent()) {
                return current.get();
            }
        }
        if (fallbackUser != null) {
            return fallbackUser;
        }
        throw new BadRequestException("Không xác định được nhân viên thực hiện phiếu kiểm kê");
    }

    private String resolveStocktakeCode(String requestedCode) {
        if (requestedCode != null && !requestedCode.isBlank()) {
            String trimmed = requestedCode.trim();
            if (stocktakeRepository.existsByStocktakeCode(trimmed)) {
                throw new BadRequestException("Mã phiếu kiểm kê '" + trimmed + "' đã tồn tại");
            }
            return trimmed;
        }
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int i = 0; i < 10; i++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String code = "STK-" + datePart + "-" + suffix;
            if (!stocktakeRepository.existsByStocktakeCode(code)) {
                return code;
            }
        }
        return "STK-" + System.currentTimeMillis();
    }
}
