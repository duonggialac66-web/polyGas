package poly.duantn.phase1;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.controller.InventoryLogController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.service.InventoryLogService;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 1 - P1-4: Controller mỏng, chỉ gọi service và bọc ApiResponse.
 */
@ExtendWith(MockitoExtension.class)
class InventoryLogControllerTest {

    @Mock private InventoryLogService inventoryLogService;

    @InjectMocks private InventoryLogController controller;

    @Test
    @DisplayName("TC-P1-4: GET danh sách trả ApiResponse bọc PageResponse từ service")
    void search_wrapsServiceResult() {
        InventoryTransactionResponse dto = InventoryTransactionResponse.builder()
                .id(UUID.randomUUID())
                .containerType("12kg")
                .type(InventoryTransactionType.EXPORT)
                .typeLabel("Xuất kho")
                .direction("OUT")
                .quantity(2)
                .beforeQuantity(10)
                .afterQuantity(8)
                .build();
        PageResponse<InventoryTransactionResponse> page = PageResponse.<InventoryTransactionResponse>builder()
                .content(List.of(dto))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(inventoryLogService.search(any())).thenReturn(page);

        InventoryLogFilterRequest filter = InventoryLogFilterRequest.builder()
                .containerType("12kg")
                .build();

        var response = controller.search(filter);

        verify(inventoryLogService).search(filter);
        ApiResponse<PageResponse<InventoryTransactionResponse>> body = response.getBody();
        assertNotNull(body);
        assertTrue(body.isSuccess());
        assertEquals(1, body.getData().getTotalElements());
        assertEquals("12kg", body.getData().getContent().get(0).getContainerType());
    }

    @Test
    @DisplayName("TC-P1-4: GET chi tiết trả đúng DTO từ service")
    void getById_returnsDto() {
        UUID id = UUID.randomUUID();
        InventoryTransactionResponse dto = InventoryTransactionResponse.builder()
                .id(id)
                .containerType("45kg")
                .build();
        when(inventoryLogService.getById(id)).thenReturn(dto);

        var response = controller.getById(id);

        assertNotNull(response.getBody());
        assertEquals(id, response.getBody().getData().getId());
    }

    @Test
    @DisplayName("TC-P1-4: Service ném lỗi không tìm thấy thì controller không nuốt lỗi")
    void getById_propagatesNotFound() {
        UUID id = UUID.randomUUID();
        when(inventoryLogService.getById(id))
                .thenThrow(new ResourceNotFoundException("Giao dịch kho", "id", id));

        assertThrows(ResourceNotFoundException.class, () -> controller.getById(id));
    }
}
