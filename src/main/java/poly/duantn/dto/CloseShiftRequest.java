package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request để chốt ca nhân viên
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CloseShiftRequest {
    
    @NotNull(message = "Employee ID không được null")
    private UUID employeeId;
    
    @NotNull(message = "Settlement date không được null")
    private LocalDate settlementDate;
    
    @NotNull(message = "Expected amount không được null")
    private BigDecimal expectedAmount;
    
    @NotNull(message = "Submitted amount không được null")
    private BigDecimal submittedAmount;
    
    private String notes;
    
    // Metadata từ shift data
    private Integer deliveryCount;
    private BigDecimal totalCollected;
    private BigDecimal totalExpenses;
}
