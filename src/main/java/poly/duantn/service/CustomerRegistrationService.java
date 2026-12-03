package poly.duantn.service;

import poly.duantn.dto.CustomerRegisterRequest;
import poly.duantn.dto.CustomerRegisterResponse;

public interface CustomerRegistrationService {

    /**
     * Đăng ký tài khoản Khách hàng mới (tạo đồng thời User role CUSTOMER và hồ sơ Customer)
     */
    CustomerRegisterResponse registerCustomer(CustomerRegisterRequest request);
}
