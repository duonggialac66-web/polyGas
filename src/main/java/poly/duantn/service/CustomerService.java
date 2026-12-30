package poly.duantn.service;

import poly.duantn.dto.CustomerProfileUpdateRequest;
import poly.duantn.dto.CustomerRequest;
import poly.duantn.dto.CustomerResponse;

import java.util.List;
import java.util.UUID;

public interface CustomerService {

    /**
     * Lấy danh bạ khách hàng
     */
    List<CustomerResponse> getAllCustomers();

    /**
     * Tìm kiếm khách hàng siêu tốc (tìm kiếm chính xác bằng nameHash hoặc tìm theo từ khóa chuẩn hóa)
     */
    List<CustomerResponse> searchCustomers(String keyword);

    /**
     * Thêm mới khách hàng với tọa độ GPS
     */
    CustomerResponse createCustomer(CustomerRequest request);

    /**
     * Lấy thông tin chi tiết một khách hàng theo ID
     */
    CustomerResponse getCustomerById(UUID id);

    /**
     * Lấy hồ sơ khách hàng đang đăng nhập (theo username trong JWT)
     */
    CustomerResponse getMyProfile(String username);

    /**
     * Khách hàng tự cập nhật hồ sơ (tên, SĐT, địa chỉ giao mặc định, ghi chú)
     */
    CustomerResponse updateMyProfile(String username, CustomerProfileUpdateRequest request);

    /**
     * Admin cập nhật thông tin khách hàng theo ID
     */
    CustomerResponse updateCustomer(UUID id, CustomerRequest request);

    /**
     * Admin khóa / mở khóa tài khoản đăng nhập Online (CUSTOMER) gắn với khách hàng
     */
    CustomerResponse toggleCustomerAccountStatus(UUID id);

    /**
     * Admin khóa / mở khóa tài khoản đăng nhập Online (CUSTOMER) gắn với khách hàng kèm lý do khóa
     */
    CustomerResponse toggleCustomerAccountStatus(UUID id, String lockReason);
}
