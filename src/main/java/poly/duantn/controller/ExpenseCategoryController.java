package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.ExpenseCategoryRequest;
import poly.duantn.dto.ExpenseCategoryResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.ExpenseCategoryService;

import java.util.List;

/**
 * REST Controller cho danh mục loại chi phí vận hành (/api/v1/expense-categories)
 */
@RestController
@RequestMapping("/api/v1/expense-categories")
@RequiredArgsConstructor
@Slf4j
public class ExpenseCategoryController {

    private final ExpenseCategoryService expenseCategoryService;

    @GetMapping
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    public ResponseEntity<ApiResponse<List<ExpenseCategoryResponse>>> getCategories() {
        List<ExpenseCategoryResponse> categories = expenseCategoryService.getCategories();
        return ResponseEntity.ok(ApiResponse.ok(categories, "Lấy danh mục loại chi phí thành công"));
    }

    @PostMapping
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    @Audit(action = "EXPENSE_CATEGORY_CREATE", entity = "ExpenseCategory")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> createCategory(
            @Valid @RequestBody ExpenseCategoryRequest request
    ) {
        ExpenseCategoryResponse created = expenseCategoryService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm loại chi phí thành công"));
    }
}
