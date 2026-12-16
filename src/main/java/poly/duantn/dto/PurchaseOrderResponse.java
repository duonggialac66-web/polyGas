package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * DTO trả về thông tin đầy đủ đơn đặt nhập hàng NCC và danh sách mặt hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderResponse {

    private UUID id;
    private String orderCode;
    private UUID supplierId;
    private String supplierName;
    private String supplierPhone;
    private UUID createdById;
    private String createdByName;
    private String createdByUsername;
    private LocalDate orderDate;
    private LocalDate expectedDate;
    private PurchaseOrderStatus status;
    private String statusLabel;
    private Boolean allowEmptyDebt;
    private Double totalAmount;
    private String notes;
    private List<PurchaseOrderItemResponse> items;
    /** Lịch sử phản hồi NCC (xác nhận / từ chối / báo giá) */
    private List<SupplierResponseDto> supplierResponses;
    /** Các đợt giao hàng NCC đã xác nhận (chia đợt) */
    private List<DeliveryBatchDto> deliveries;
    private LocalDateTime createdAt;

    public static PurchaseOrderResponse fromEntity(PurchaseOrder po) {
        if (po == null) {
            return null;
        }

        UUID supplierId = null;
        String supplierName = null;
        String supplierPhone = null;
        try {
            if (po.getSupplier() != null) {
                supplierId = po.getSupplier().getId();
                supplierName = po.getSupplier().getName();
                supplierPhone = po.getSupplier().getPhone();
            }
        } catch (Exception ignored) {
        }

        UUID createdById = null;
        String createdByName = null;
        String createdByUsername = null;
        try {
            if (po.getCreatedBy() != null) {
                createdById = po.getCreatedBy().getId();
                createdByName = po.getCreatedBy().getName();
                createdByUsername = po.getCreatedBy().getUsername();
            }
        } catch (Exception ignored) {
        }

        List<PurchaseOrderItemResponse> itemResponses = Collections.emptyList();
        try {
            if (po.getItems() != null) {
                itemResponses = po.getItems().stream()
                        .map(PurchaseOrderItemResponse::fromEntity)
                        .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
        }

        List<SupplierResponseDto> responseDtos = Collections.emptyList();
        try {
            if (po.getSupplierResponses() != null) {
                responseDtos = po.getSupplierResponses().stream()
                        .map(SupplierResponseDto::fromEntity)
                        .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
        }

        List<DeliveryBatchDto> deliveryDtos = Collections.emptyList();
        try {
            if (po.getDeliveries() != null) {
                deliveryDtos = po.getDeliveries().stream()
                        .map(DeliveryBatchDto::fromEntity)
                        .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
        }

        return PurchaseOrderResponse.builder()
                .id(po.getId())
                .orderCode(po.getOrderCode())
                .supplierId(supplierId)
                .supplierName(supplierName)
                .supplierPhone(supplierPhone)
                .createdById(createdById)
                .createdByName(createdByName)
                .createdByUsername(createdByUsername)
                .orderDate(po.getOrderDate())
                .expectedDate(po.getExpectedDate())
                .status(po.getStatus())
                .statusLabel(po.getStatus() != null ? po.getStatus().getLabel() : null)
                .allowEmptyDebt(po.getAllowEmptyDebt())
                .totalAmount(po.getTotalAmount())
                .notes(po.getNotes())
                .items(itemResponses)
                .supplierResponses(responseDtos)
                .deliveries(deliveryDtos)
                .createdAt(po.getCreatedAt())
                .build();
    }
}
