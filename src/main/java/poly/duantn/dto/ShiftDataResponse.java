package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Response cho API lấy dữ liệu ca làm việc của nhân viên
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftDataResponse {
    
    private UUID employeeId;
    private String employeeName;
    private String employeeUsername;
    private LocalDate settlementDate;
    
    // Delivery data
    private Integer deliveryCount;
    /** Tổng tiền mặt thực thu shipper giữ trong ca (tính vào tiền phải nộp) */
    private BigDecimal totalCollected;
    /** Tổng tiền khách chuyển khoản trong ca (hiển thị riêng để đối chiếu, không cộng vào tiền mặt phải nộp) */
    private BigDecimal totalTransfer;
    private List<DeliveryItem> deliveries;
    
    // Expense data
    private List<ExpenseItem> expenses;
    private BigDecimal totalExpenses;
    
    // Calculated amounts
    private BigDecimal expectedAmount; // totalCollected - totalExpenses
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItem {
        private UUID deliveryReportId;
        private String orderCode;
        private String containerType;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal total;
        private BigDecimal amountCollected;
        private BigDecimal cashCollected;
        private BigDecimal transferCollected;
        private String customerName;
        private String deliveryTime;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpenseItem {
        private UUID expenseId;
        private String expenseType;
        private BigDecimal amount;
        private String description;
        private String category;
    }
}
