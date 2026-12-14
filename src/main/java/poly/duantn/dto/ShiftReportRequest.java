package poly.duantn.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO shipper kết thúc ca và gửi báo cáo cho admin
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftReportRequest {

    @Size(max = 1000, message = "Ghi chú báo cáo tối đa 1000 ký tự")
    private String note;
}
