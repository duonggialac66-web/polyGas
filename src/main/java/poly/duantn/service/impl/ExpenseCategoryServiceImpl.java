package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.ExpenseCategoryRequest;
import poly.duantn.dto.ExpenseCategoryResponse;
import poly.duantn.entity.ExpenseCategory;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.ExpenseCategoryRepository;
import poly.duantn.service.ExpenseCategoryService;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseCategoryServiceImpl implements ExpenseCategoryService {

    private static final int MAX_NAME_LENGTH = 100;

    private final ExpenseCategoryRepository expenseCategoryRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> getCategories() {
        return expenseCategoryRepository.findAllByOrderByNameAsc().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse createCategory(ExpenseCategoryRequest request) {
        String rawName = request != null ? request.getName() : null;
        String displayName = ExpenseCategory.cleanName(rawName);

        if (displayName.isEmpty()) {
            throw new BadRequestException("Tên loại chi phí không được để trống");
        }
        if (displayName.length() > MAX_NAME_LENGTH) {
            throw new BadRequestException("Tên loại chi phí không được vượt quá " + MAX_NAME_LENGTH + " ký tự");
        }

        String normalized = ExpenseCategory.buildKey(displayName);
        if (expenseCategoryRepository.existsByNormalizedName(normalized)) {
            throw new BadRequestException("Loại chi phí '" + displayName + "' đã tồn tại");
        }

        try {
            ExpenseCategory category = ExpenseCategory.builder()
                    .name(displayName)
                    .normalizedName(normalized)
                    .build();
            ExpenseCategory saved = expenseCategoryRepository.save(category);
            log.info("Created expense category id={}, name={}", saved.getId(), saved.getName());
            return mapToResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            // Xử lý trường hợp 2 request đồng thời cùng tạo một loại chi phí
            throw new BadRequestException("Loại chi phí '" + displayName + "' đã tồn tại");
        }
    }

    private ExpenseCategoryResponse mapToResponse(ExpenseCategory category) {
        return ExpenseCategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .createdAt(category.getCreatedAt())
                .build();
    }
}
