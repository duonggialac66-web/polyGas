package poly.duantn.stocktake;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.*;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Stocktake;
import poly.duantn.entity.StocktakeItem;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.StocktakeStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.StocktakeRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.impl.StocktakeServiceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StocktakeAuditLogTest {

    private static Validator validator;

    @Mock private StocktakeRepository stocktakeRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private InventoryService inventoryService;

    @InjectMocks private StocktakeServiceImpl stocktakeService;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("TC-STK-ENUM: Kiểm tra trạng thái terminal của StocktakeStatus")
    void testStocktakeStatusTerminal() {
        assertFalse(StocktakeStatus.DRAFT.isTerminal());
        assertFalse(StocktakeStatus.IN_PROGRESS.isTerminal());
        assertTrue(StocktakeStatus.COMPLETED.isTerminal());
        assertTrue(StocktakeStatus.CANCELLED.isTerminal());
    }

    @Test
    @DisplayName("TC-STK-ITEM: Tính toán chênh lệch tồn kho thực tế vs hệ thống chính xác")
    void testStocktakeItemCalculateDifferences() {
        StocktakeItem item = StocktakeItem.builder()
                .systemFullQty(100)
                .actualFullQty(97)
                .systemEmptyQty(30)
                .actualEmptyQty(32)
                .build();
        item.calculateDifferences();

        assertEquals(-3, item.getDiffFull());
        assertEquals(2, item.getDiffEmpty());
    }

    @Test
    @DisplayName("TC-STK-DTO: Bắt lỗi validation khi tạo phiếu kiểm kê thiếu items hoặc số lượng âm")
    void testStocktakeDtoValidation() {
        StocktakeRequest invalidReq = StocktakeRequest.builder()
                .items(Collections.emptyList())
                .build();
        Set<ConstraintViolation<StocktakeRequest>> violations = validator.validate(invalidReq);
        assertFalse(violations.isEmpty());

        StocktakeItemRequest invalidItem = StocktakeItemRequest.builder()
                .inventoryId(null)
                .actualFullQty(-1)
                .actualEmptyQty(-5)
                .build();
        assertEquals(3, validator.validate(invalidItem).size());
    }

    @Test
    @DisplayName("TC-STK-CREATE: Tạo phiếu kiểm kê snapshot tồn hệ thống, tính chênh lệch và ghi log")
    void testCreateStocktakeSnapshotsSystemQtyAndLogsChange() {
        UUID userId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        User creator = User.builder().id(userId).username("admin").name("Quản trị viên").role(Role.ADMIN).build();
        Inventory inv = Inventory.builder().id(invId).containerType("Bình 12kg Xám").fullQuantity(100).emptyQuantity(30).build();

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(creator));
        when(stocktakeRepository.existsByStocktakeCode(anyString())).thenReturn(false);
        when(inventoryRepository.findById(invId)).thenReturn(Optional.of(inv));
        when(stocktakeRepository.save(any(Stocktake.class))).thenAnswer(invocation -> {
            Stocktake s = invocation.getArgument(0);
            s.setId(UUID.randomUUID());
            s.setCreatedAt(LocalDateTime.now());
            return s;
        });

        StocktakeRequest req = StocktakeRequest.builder()
                .stocktakeDate(LocalDate.now())
                .notes("Kiểm kê cuối tháng")
                .items(List.of(
                        StocktakeItemRequest.builder()
                                .inventoryId(invId)
                                .actualFullQty(98)
                                .actualEmptyQty(31)
                                .notes("Hao hụt 2 bình đầy, dư 1 vỏ")
                                .build()
                ))
                .build();

        StocktakeResponse res = stocktakeService.createStocktake(req, "admin");

        assertNotNull(res.getId());
        assertEquals(StocktakeStatus.DRAFT, res.getStatus());
        assertEquals(-2, res.getTotalDiffFull());
        assertEquals(1, res.getTotalDiffEmpty());
        assertEquals(1, res.getItems().size());
        assertEquals(100, res.getItems().get(0).getSystemFullQty());
        assertEquals(98, res.getItems().get(0).getActualFullQty());
    }

    @Test
    @DisplayName("TC-STK-DUP: Chặn tạo phiếu kiểm kê có 2 dòng trùng loại bình")
    void testCreateStocktakeRejectsDuplicateInventory() {
        UUID invId = UUID.randomUUID();
        User creator = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(creator));
        when(stocktakeRepository.existsByStocktakeCode(anyString())).thenReturn(false);

        StocktakeRequest req = StocktakeRequest.builder()
                .items(List.of(
                        StocktakeItemRequest.builder().inventoryId(invId).actualFullQty(10).actualEmptyQty(5).build(),
                        StocktakeItemRequest.builder().inventoryId(invId).actualFullQty(12).actualEmptyQty(5).build()
                ))
                .build();

        assertThrows(BadRequestException.class, () -> stocktakeService.createStocktake(req, "admin"));
    }

    @Test
    @DisplayName("TC-STK-COMPLETE: Hoàn thành phiếu kiểm kê cập nhật tồn kho và khóa chỉnh sửa")
    void testCompleteStocktakeUpdatesInventoryAndLocks() {
        UUID stkId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        User creator = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();
        Inventory inv = Inventory.builder().id(invId).containerType("Bình 12kg Đỏ").fullQuantity(80).emptyQuantity(25).build();

        StocktakeItem item = StocktakeItem.builder()
                .id(UUID.randomUUID())
                .inventory(inv)
                .systemFullQty(80)
                .actualFullQty(75)
                .systemEmptyQty(25)
                .actualEmptyQty(27)
                .build();
        item.calculateDifferences();

        Stocktake stocktake = Stocktake.builder()
                .id(stkId)
                .stocktakeCode("STK-20261202-0001")
                .createdBy(creator)
                .stocktakeDate(LocalDate.now())
                .status(StocktakeStatus.DRAFT)
                .items(new ArrayList<>(List.of(item)))
                .build();
        item.setStocktake(stocktake);

        when(stocktakeRepository.findByIdWithDetails(stkId)).thenReturn(Optional.of(stocktake));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(creator));
        when(stocktakeRepository.save(any(Stocktake.class))).thenAnswer(i -> i.getArgument(0));
        // P0-6: applyInventoryAdjustment khóa bi quan theo containerType trước khi ghi tồn
        when(inventoryRepository.findByContainerTypeWithLock("Bình 12kg Đỏ")).thenReturn(Optional.of(inv));
        // P1-3: tồn bình đầy đi qua InventoryService.adjust
        doAnswer(i -> {
            inv.setFullQuantity(i.getArgument(1));
            return null;
        }).when(inventoryService).adjust(
                eq("Bình 12kg Đỏ"), eq(75), anyString(),
                eq("STOCKTAKE:" + stkId + ":" + invId), eq(creator.getId()));
        // Vỏ rỗng cũng đi qua InventoryService.adjustEmptyQuantity để có nhật ký kho
        doAnswer(i -> {
            inv.setEmptyQuantity(i.getArgument(1));
            return null;
        }).when(inventoryService).adjustEmptyQuantity(
                eq("Bình 12kg Đỏ"), eq(27), anyString(),
                eq(InventoryReferenceType.STOCKTAKE), eq(stocktake.getStocktakeCode()),
                eq("STOCKTAKE:" + stkId + ":" + invId + ":EMPTY"), eq(creator.getId()));

        StocktakeResponse completed = stocktakeService.completeStocktake(stkId, "Chốt số liệu kiểm kê", "admin");

        assertEquals(StocktakeStatus.COMPLETED, completed.getStatus());
        assertEquals(75, inv.getFullQuantity());
        assertEquals(27, inv.getEmptyQuantity());
        verify(inventoryService).adjust(eq("Bình 12kg Đỏ"), eq(75), anyString(),
                eq("STOCKTAKE:" + stkId + ":" + invId), eq(creator.getId()));
        verify(inventoryService).adjustEmptyQuantity(
                eq("Bình 12kg Đỏ"), eq(27), anyString(),
                eq(InventoryReferenceType.STOCKTAKE), eq(stocktake.getStocktakeCode()),
                eq("STOCKTAKE:" + stkId + ":" + invId + ":EMPTY"), eq(creator.getId()));

        assertThrows(BadRequestException.class, () ->
                stocktakeService.updateStocktake(stkId, StocktakeRequest.builder()
                        .items(List.of(StocktakeItemRequest.builder().inventoryId(invId).actualFullQty(1).actualEmptyQty(1).build()))
                        .build(), "admin"));
    }

    @Test
    @DisplayName("TC-STK-CANCEL: Hủy phiếu kiểm kê bắt buộc nhập lý do")
    void testCancelStocktakeRequiresReason() {
        UUID stkId = UUID.randomUUID();
        Stocktake stocktake = Stocktake.builder()
                .id(stkId)
                .stocktakeCode("STK-20261202-0002")
                .status(StocktakeStatus.DRAFT)
                .build();
        when(stocktakeRepository.findByIdWithDetails(stkId)).thenReturn(Optional.of(stocktake));

        assertThrows(BadRequestException.class, () -> stocktakeService.cancelStocktake(stkId, "  ", "admin"));
    }
}
