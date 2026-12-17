package poly.duantn.service;

import poly.duantn.dto.ExpenseCategoryRequest;
import poly.duantn.dto.ExpenseCategoryResponse;

import java.util.List;

public interface ExpenseCategoryService {

    /**
     * Lấy toàn bộ danh mục loại chi phí (sắp xếp theo tên).
     */
    List<ExpenseCategoryResponse> getCategories();

    /**
     * Tạo mới loại chi phí; chống trùng tên (không phân biệt hoa/thường, khoảng trắng thừa).
     */
    ExpenseCategoryResponse createCategory(ExpenseCategoryRequest request);
}
