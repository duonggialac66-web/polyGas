package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Stocktake;
import poly.duantn.entity.enums.StocktakeStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * DTO trả về thông tin đầy đủ phiếu kiểm kê kho và các dòng đối chiếu
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StocktakeResponse {

    private UUID id;
    private String stocktakeCode;
    private UUID createdById;
    private String createdByName;
    private String createdByUsername;
    private LocalDate stocktakeDate;
    private StocktakeStatus status;
    private String statusLabel;
    private String notes;
    private Integer totalDiffFull;
    private Integer totalDiffEmpty;
    private List<StocktakeItemResponse> items;
    private LocalDateTime createdAt;

    public static StocktakeResponse fromEntity(Stocktake stocktake) {
        if (stocktake == null) {
            return null;
        }

        UUID createdById = null;
        String createdByName = null;
        String createdByUsername = null;
        try {
            if (stocktake.getCreatedBy() != null) {
                createdById = stocktake.getCreatedBy().getId();
                createdByName = stocktake.getCreatedBy().getName();
                createdByUsername = stocktake.getCreatedBy().getUsername();
            }
        } catch (Exception ignored) {
        }

        List<StocktakeItemResponse> itemResponses = Collections.emptyList();
        int sumDiffFull = 0;
        int sumDiffEmpty = 0;
        try {
            if (stocktake.getItems() != null) {
                itemResponses = stocktake.getItems().stream()
                        .map(StocktakeItemResponse::fromEntity)
                        .collect(Collectors.toList());
                sumDiffFull = itemResponses.stream()
                        .mapToInt(i -> i.getDiffFull() != null ? i.getDiffFull() : 0)
                        .sum();
                sumDiffEmpty = itemResponses.stream()
                        .mapToInt(i -> i.getDiffEmpty() != null ? i.getDiffEmpty() : 0)
                        .sum();
            }
        } catch (Exception ignored) {
        }

        return StocktakeResponse.builder()
                .id(stocktake.getId())
                .stocktakeCode(stocktake.getStocktakeCode())
                .createdById(createdById)
                .createdByName(createdByName)
                .createdByUsername(createdByUsername)
                .stocktakeDate(stocktake.getStocktakeDate())
                .status(stocktake.getStatus())
                .statusLabel(stocktake.getStatus() != null ? stocktake.getStatus().getLabel() : null)
                .notes(stocktake.getNotes())
                .totalDiffFull(sumDiffFull)
                .totalDiffEmpty(sumDiffEmpty)
                .items(itemResponses)
                .createdAt(stocktake.getCreatedAt())
                .build();
    }
}
