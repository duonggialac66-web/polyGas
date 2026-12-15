package poly.duantn.phase1;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryTransactionRepository;
import poly.duantn.service.impl.InventoryLogServiceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 1 - P1-4: Truy vấn nhật ký kho — map DTO, sắp xếp, chặn tham số sai.
 */
@ExtendWith(MockitoExtension.class)
class InventoryLogServiceTest {

    @Mock private InventoryTransactionRepository inventoryTransactionRepository;

    @InjectMocks private InventoryLogServiceImpl service;

    @Test
    @DisplayName("TC-P1-4: Map entity sang DTO đầy đủ, sắp xếp createdAt giảm dần")
    void search_mapsTransactionsToDto() {
        UUID inventoryId = UUID.randomUUID();
        Inventory inventory = Inventory.builder().id(inventoryId).containerType("12kg").build();
        User user = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        InventoryTransaction tx = InventoryTransaction.builder()
                .id(UUID.randomUUID())
                .inventory(inventory)
                .containerType("12kg")
                .type(InventoryTransactionType.EXPORT)
                .direction("OUT")
                .quantity(2)
                .beforeQuantity(10)
                .afterQuantity(8)
                .referenceType(InventoryReferenceType.DELIVERY_REPORT)
                .referenceId("DR-001")
                .note("Giao hàng")
                .performedBy(user)
                .createdAt(LocalDateTime.now())
                .build();

        when(inventoryTransactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    return new PageImpl<>(List.of(tx), pageable, 1);
                });

        InventoryLogFilterRequest filter = InventoryLogFilterRequest.builder()
                .containerType("12kg")
                .type(InventoryTransactionType.EXPORT)
                .from(LocalDate.now().minusDays(1))
                .to(LocalDate.now())
                .build();

        PageResponse<InventoryTransactionResponse> page = service.search(filter);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(inventoryTransactionRepository).findAll(any(Specification.class), pageableCaptor.capture());
        Pageable used = pageableCaptor.getValue();
        assertEquals(0, used.getPageNumber());
        assertEquals(20, used.getPageSize());
        assertEquals(Sort.Direction.DESC, used.getSort().getOrderFor("createdAt").getDirection());

        assertEquals(1, page.getTotalElements());
        assertEquals(1, page.getContent().size());

        InventoryTransactionResponse dto = page.getContent().get(0);
        assertEquals(inventoryId, dto.getInventoryId());
        assertEquals("12kg", dto.getContainerType());
        assertEquals(InventoryTransactionType.EXPORT, dto.getType());
        assertEquals("Xuất kho", dto.getTypeLabel());
        assertEquals("OUT", dto.getDirection());
        assertEquals(2, dto.getQuantity());
        assertEquals(10, dto.getBeforeQuantity());
        assertEquals(8, dto.getAfterQuantity());
        assertEquals(InventoryReferenceType.DELIVERY_REPORT, dto.getReferenceType());
        assertEquals("Báo cáo giao hàng", dto.getReferenceTypeLabel());
        assertEquals("DR-001", dto.getReferenceId());
        assertEquals(user.getId(), dto.getPerformedById());
        assertEquals("shipper01", dto.getPerformedByUsername());
        assertEquals("Giao hàng", dto.getNote());
    }

    @Test
    @DisplayName("TC-P1-4: Giới hạn size tối đa 200 và page âm quy về 0")
    void search_clampsPageAndSize() {
        when(inventoryTransactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<InventoryTransaction>(List.of(), invocation.getArgument(1), 0));

        InventoryLogFilterRequest filter = InventoryLogFilterRequest.builder()
                .page(-5)
                .size(1000)
                .build();

        service.search(filter);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(inventoryTransactionRepository).findAll(any(Specification.class), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(200, captor.getValue().getPageSize());
    }

    @Test
    @DisplayName("TC-P1-4: from > to phải trả lỗi 400")
    void search_rejectsInvalidDateRange() {
        InventoryLogFilterRequest filter = InventoryLogFilterRequest.builder()
                .from(LocalDate.now())
                .to(LocalDate.now().minusDays(1))
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.search(filter));
        assertTrue(ex.getMessage().contains("from"));
    }

    @Test
    @DisplayName("TC-P1-4: Không truyền filter vẫn trả trang mặc định")
    void search_handlesNullFilter() {
        when(inventoryTransactionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<InventoryTransaction>(List.of(), invocation.getArgument(1), 0));

        PageResponse<InventoryTransactionResponse> page = service.search(null);

        assertNotNull(page);
        assertEquals(0, page.getTotalElements());
    }

    @Test
    @DisplayName("TC-P1-4: Không tìm thấy giao dịch trả ResourceNotFoundException")
    void getById_throwsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(inventoryTransactionRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getById(id));
    }

    @Test
    @DisplayName("TC-P1-4: Tìm thấy giao dịch trả DTO")
    void getById_mapsEntity() {
        UUID id = UUID.randomUUID();
        InventoryTransaction tx = InventoryTransaction.builder()
                .id(id)
                .containerType("45kg")
                .type(InventoryTransactionType.IMPORT)
                .direction("IN")
                .quantity(5)
                .beforeQuantity(0)
                .afterQuantity(5)
                .referenceType(InventoryReferenceType.GOODS_RECEIPT)
                .referenceId("GRN-001")
                .createdAt(LocalDateTime.now())
                .build();
        when(inventoryTransactionRepository.findById(id)).thenReturn(Optional.of(tx));

        InventoryTransactionResponse dto = service.getById(id);

        assertEquals(id, dto.getId());
        assertEquals(InventoryTransactionType.IMPORT, dto.getType());
        assertEquals("Nhập kho", dto.getTypeLabel());
        assertNull(dto.getPerformedByUsername());
    }
}
