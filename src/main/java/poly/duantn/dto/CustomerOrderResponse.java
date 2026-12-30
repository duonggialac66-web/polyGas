package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.security.SensitiveDataMasker;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * DTO trả về thông tin hoàn chỉnh của đơn đặt gas trực tuyến
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderResponse {

    private UUID id;
    private String orderCode;
    private UUID customerId;
    private String customerName;
    private String customerPhone;
    private String customerTier;
    private UUID assignedEmployeeId;
    private String assignedEmployeeName;
    private String deliveryAddress;
    private Double latitude;
    private Double longitude;
    private Double totalAmount;
    private Double totalCost;
    private Double totalProfit;
    private CustomerOrderStatus status;
    private String statusLabel;
    private String cancelReason;
    private String notes;
    private List<CustomerOrderItemResponse> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UUID createdById;
    private String createdByName;
    private UUID approvedById;
    private String approvedByName;
    private LocalDateTime approvedAt;
    private UUID assignedById;
    private String assignedByName;
    private LocalDateTime assignedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private UUID lastModifiedById;
    private String lastModifiedByName;
    private String deliveryZone;
    private Double deliveryDistanceKm;

    public static CustomerOrderResponse fromEntity(CustomerOrderEntity order) {
        if (order == null) {
            return null;
        }

        UUID customerId = null;
        String customerName = null;
        String customerPhone = null;
        String customerTier = null;
        try {
            if (order.getCustomer() != null) {
                customerId = order.getCustomer().getId();
                customerName = order.getCustomer().getName();
                customerPhone = order.getCustomer().getPhone();
                customerTier = order.getCustomer().getCustomerTier();
            }
        } catch (Exception ignored) {
        }

        UUID employeeId = null;
        String employeeName = null;
        try {
            if (order.getAssignedEmployee() != null) {
                employeeId = order.getAssignedEmployee().getId();
                employeeName = order.getAssignedEmployee().getName();
            }
        } catch (Exception ignored) {
        }

        List<CustomerOrderItemResponse> itemResponses = Collections.emptyList();
        try {
            if (order.getItems() != null) {
                itemResponses = order.getItems().stream()
                        .map(CustomerOrderItemResponse::fromEntity)
                        .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
        }

        // Tính giá vốn và lợi nhuận khi đơn đã hoàn thành
        Double totalCost = null;
        Double totalProfit = null;
        if (order.getStatus() == CustomerOrderStatus.COMPLETED && order.getItems() != null) {
            try {
                double cost = order.getItems().stream()
                        .mapToDouble(item -> {
                            double cp = 0.0;
                            if (item.getInventory() != null && item.getInventory().getCostPrice() != null) {
                                cp = item.getInventory().getCostPrice();
                            }
                            int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                            return cp * qty;
                        }).sum();
                totalCost = cost;
                totalProfit = (order.getTotalAmount() != null ? order.getTotalAmount() : 0.0) - cost;
            } catch (Exception ignored) {
            }
        }

        return CustomerOrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .customerId(customerId)
                .customerName(customerName)
                .customerPhone(customerPhone)
                .customerTier(customerTier)
                .assignedEmployeeId(employeeId)
                .assignedEmployeeName(employeeName)
                .deliveryAddress(order.getDeliveryAddress())
                .latitude(order.getLatitude())
                .longitude(order.getLongitude())
                .totalAmount(order.getTotalAmount())
                .totalCost(SensitiveDataMasker.maskCost(totalCost))
                .totalProfit(SensitiveDataMasker.maskProfit(totalProfit))
                .status(order.getStatus())
                .statusLabel(order.getStatus() != null ? order.getStatus().getLabel() : null)
                .cancelReason(order.getCancelReason())
                .notes(order.getNotes())
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .createdById(safeUserId(order.getCreatedBy()))
                .createdByName(safeUserName(order.getCreatedBy()))
                .approvedById(safeUserId(order.getApprovedBy()))
                .approvedByName(safeUserName(order.getApprovedBy()))
                .approvedAt(order.getApprovedAt())
                .assignedById(safeUserId(order.getAssignedBy()))
                .assignedByName(safeUserName(order.getAssignedBy()))
                .assignedAt(order.getAssignedAt())
                .acceptedAt(order.getAcceptedAt())
                .completedAt(order.getCompletedAt())
                .lastModifiedById(safeUserId(order.getLastModifiedBy()))
                .lastModifiedByName(safeUserName(order.getLastModifiedBy()))
                .deliveryZone(order.getDeliveryZone())
                .deliveryDistanceKm(order.getDeliveryDistanceKm())
                .build();
    }

    private static UUID safeUserId(poly.duantn.entity.User user) {
        try {
            return user != null ? user.getId() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String safeUserName(poly.duantn.entity.User user) {
        try {
            return user != null ? user.getName() : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
