package poly.duantn.service.impl;

import lombok.extern.slf4j.Slf4j;
import poly.duantn.dto.ShellReturnItem;
import poly.duantn.entity.DeliveryReportShellReturn;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.CylinderService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Helper dùng chung giữa hoàn thành đơn online ({@link OrderCompletionServiceImpl})
 * và tạo báo cáo giao trực tiếp ({@link DeliveryReportServiceImpl}) để xử lý vỏ thu về
 * và ghi sổ công nợ vỏ qua {@link CylinderService}.
 */
@Slf4j
final class ShellReturnSupport {

    private ShellReturnSupport() {
    }

    /**
     * Gộp vỏ thu về theo từng loại tồn kho. Vỏ lạ (isForeign) chỉ ghi nhận, không cộng tồn.
     */
    static ShellAggregate aggregateShellReturns(List<ShellReturnItem> shellReturns) {
        ShellAggregate result = new ShellAggregate();
        if (shellReturns == null) {
            return result;
        }

        for (ShellReturnItem shellItem : shellReturns) {
            if (shellItem == null) {
                continue;
            }
            int goodQty = shellItem.getQuantity() != null ? shellItem.getQuantity() : 0;
            int damagedQty = shellItem.getDamagedQty() != null ? shellItem.getDamagedQty() : 0;
            if (goodQty < 0 || damagedQty < 0) {
                throw new BadRequestException("Số lượng vỏ thu về không được là số âm");
            }
            if (goodQty <= 0 && damagedQty <= 0) {
                continue;
            }

            if (Boolean.TRUE.equals(shellItem.getIsForeign())) {
                double extraAmount = shellItem.getExtraAmount() != null ? shellItem.getExtraAmount() : 0.0;
                if (extraAmount < 0) {
                    throw new BadRequestException("Số tiền bù vỏ lạ không được là số âm");
                }
                result.foreignReturns.add(new ForeignReturn(goodQty, damagedQty, extraAmount));
                result.foreignExtraAmount += extraAmount;
                log.info("Thu vỏ lạ: +{} vỏ đạt, +{} vỏ hỏng, tiền bù {}", goodQty, damagedQty, extraAmount);
            } else {
                if (shellItem.getInventoryId() == null) {
                    throw new BadRequestException("Vui lòng chọn loại vỏ thu về");
                }
                result.goodByInventory.merge(shellItem.getInventoryId(), goodQty, Integer::sum);
                result.damagedByInventory.merge(shellItem.getInventoryId(), damagedQty, Integer::sum);
            }

            result.totalGoodShells += goodQty;
            result.totalDamagedShells += damagedQty;
        }
        return result;
    }

    /**
     * Dựng chi tiết vỏ để gắn vào phiếu giao gas (không cập nhật tồn; CylinderService xử lý khi có customer).
     */
    static void buildShellReturnEntities(ShellAggregate shells, InventoryRepository inventoryRepository) {
        for (Map.Entry<UUID, Integer> entry : shells.goodByInventory.entrySet()) {
            UUID inventoryId = entry.getKey();
            int goodQty = entry.getValue();
            int damagedQty = shells.damagedByInventory.getOrDefault(inventoryId, 0);

            Inventory shellInventory = inventoryRepository.findById(inventoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", inventoryId));

            shells.entities.add(DeliveryReportShellReturn.builder()
                    .inventory(shellInventory)
                    .isForeign(false)
                    .extraAmount(0.0)
                    .goodQuantity(goodQty)
                    .damagedQuantity(damagedQty)
                    .build());

            log.info("Thu vỏ {}: +{} vỏ đạt, +{} vỏ hỏng",
                    shellInventory.getContainerType(), goodQty, damagedQty);
        }

        for (ForeignReturn foreign : shells.foreignReturns) {
            shells.entities.add(DeliveryReportShellReturn.builder()
                    .inventory(null)
                    .isForeign(true)
                    .extraAmount(foreign.extraAmount())
                    .goodQuantity(foreign.goodQuantity())
                    .damagedQuantity(foreign.damagedQuantity())
                    .build());
        }
    }

    /**
     * Ghi sổ vỏ thu về (đạt / hỏng / vỏ lạ) qua {@link CylinderService}.
     */
    static void recordCylinderReturns(UUID customerId,
                                      UUID orderId,
                                      String keyPrefix,
                                      ShellAggregate shells,
                                      InventoryRepository inventoryRepository,
                                      CylinderService cylinderService,
                                      String username) {
        for (Map.Entry<UUID, Integer> entry : shells.goodByInventory.entrySet()) {
            int quantity = entry.getValue();
            if (quantity <= 0) {
                continue;
            }
            Inventory inventory = inventoryRepository.findById(entry.getKey()).orElse(null);
            if (inventory == null) {
                continue;
            }
            String key = String.format("%s:%s:RETURN_IN:GOOD", keyPrefix, entry.getKey());
            cylinderService.recordReturn(
                    customerId, orderId, entry.getKey(), inventory.getContainerType(),
                    CylinderCondition.GOOD, quantity, 0.0, username, key);
        }

        for (Map.Entry<UUID, Integer> entry : shells.damagedByInventory.entrySet()) {
            int quantity = entry.getValue();
            if (quantity <= 0) {
                continue;
            }
            Inventory inventory = inventoryRepository.findById(entry.getKey()).orElse(null);
            if (inventory == null) {
                continue;
            }
            String key = String.format("%s:%s:RETURN_IN:DAMAGED", keyPrefix, entry.getKey());
            cylinderService.recordReturn(
                    customerId, orderId, entry.getKey(), inventory.getContainerType(),
                    CylinderCondition.DAMAGED, quantity, 0.0, username, key);
        }

        int foreignIndex = 0;
        for (ForeignReturn foreign : shells.foreignReturns) {
            int quantity = foreign.goodQuantity() + foreign.damagedQuantity();
            if (quantity <= 0) {
                continue;
            }
            foreignIndex++;
            String key = String.format("%s:FOREIGN:%d", keyPrefix, foreignIndex);
            cylinderService.recordReturn(
                    customerId, orderId, null, null,
                    CylinderCondition.FOREIGN, quantity, foreign.extraAmount(), username, key);
        }
    }

    static final class ShellAggregate {
        final Map<UUID, Integer> goodByInventory = new LinkedHashMap<>();
        final Map<UUID, Integer> damagedByInventory = new LinkedHashMap<>();
        final List<DeliveryReportShellReturn> entities = new ArrayList<>();
        final List<ForeignReturn> foreignReturns = new ArrayList<>();
        double foreignExtraAmount = 0.0;
        int totalGoodShells = 0;
        int totalDamagedShells = 0;
    }

    record ForeignReturn(int goodQuantity, int damagedQuantity, double extraAmount) {
    }
}
