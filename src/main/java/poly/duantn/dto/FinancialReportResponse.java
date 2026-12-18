package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Số liệu tài chính tổng hợp thực tế từ dữ liệu nghiệp vụ (không hardcode):
 * <ul>
 *   <li>Doanh thu: từ báo cáo giao gas ({@code bao_cao_giao_hang}) theo ngày giao.</li>
 *   <li>Chi phí: chi phí vận hành ({@code chi_phi}) + mua vỏ rỗng ({@code phieu_mua_vo})
 *       + hóa đơn NCC khí (không gắn phiếu mua vỏ, trạng thái RECORDED/PAID).</li>
 *   <li>Công nợ phải thu: phần còn thiếu của báo cáo giao gas; phải trả: hóa đơn NCC RECORDED.</li>
 * </ul>
 * Các chỉ số kỳ (period) lọc theo startDate..endDate; các chỉ số số dư (accountsReceivable,
 * accountsPayable, cashBalance) luôn tính toàn bộ đến hiện tại.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialReportResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private String period;
    private String monthLabel;

    // ===== Đơn hàng / vận hành =====
    private long totalOrders;
    private long deliveryCount;
    private long deliveredQuantity;
    private long activeCustomers;
    private int lowStockItems;
    private long pendingApprovals;

    // ===== Doanh thu kỳ =====
    private double totalRevenue;
    private double cashReceived;
    private double transferReceived;
    private double periodReceivable;

    // ===== Chi phí / lợi nhuận kỳ =====
    private double operatingExpense;
    private double shellPurchaseCost;
    private double supplierInvoiceCost;
    private double cogs;
    private double totalExpense;
    private double grossProfit;
    private double netProfit;

    // ===== Doanh thu / chi phí / lợi nhuận tháng =====
    private double monthlyRevenue;
    private double monthlyExpense;
    private double monthlyProfit;

    // ===== Số dư hiện tại =====
    private double accountsReceivable;
    private double accountsPayable;
    private double cashBalance;
}
