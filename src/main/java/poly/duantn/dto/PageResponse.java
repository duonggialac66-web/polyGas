package poly.duantn.dto;

import lombok.*;

import java.util.List;

/**
 * Phong bì dữ liệu phân trang chuẩn cho các API danh sách.
 * Không trả trực tiếp {@code org.springframework.data.domain.Page} để tránh lộ cấu trúc nội bộ của Spring Data.
 *
 * @param <T> Kiểu dữ liệu của từng phần tử trong trang
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean hasNext;
    private boolean hasPrevious;

    public static <T> PageResponse<T> from(org.springframework.data.domain.Page<T> page) {
        return PageResponse.<T>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .hasNext(page.hasNext())
                .hasPrevious(page.hasPrevious())
                .build();
    }
}
