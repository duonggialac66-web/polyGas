package poly.duantn.service;

import poly.duantn.dto.StocktakeRequest;
import poly.duantn.dto.StocktakeResponse;
import poly.duantn.entity.enums.StocktakeStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service quản lý phiếu kiểm kê kho định kỳ
 */
public interface StocktakeService {

    List<StocktakeResponse> getAllStocktakes(StocktakeStatus status, LocalDate fromDate, LocalDate toDate, String keyword);

    StocktakeResponse getStocktakeById(UUID id);

    StocktakeResponse createStocktake(StocktakeRequest request, String currentUsername);

    StocktakeResponse updateStocktake(UUID id, StocktakeRequest request, String currentUsername);

    StocktakeResponse completeStocktake(UUID id, String reason, String currentUsername);

    StocktakeResponse cancelStocktake(UUID id, String reason, String currentUsername);

    void deleteStocktake(UUID id, String reason, String currentUsername);
}
