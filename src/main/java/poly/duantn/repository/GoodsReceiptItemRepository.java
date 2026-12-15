package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.GoodsReceiptItem;

import java.util.List;
import java.util.UUID;

/**
 * Phase 2 - P2-1: Repository cho Chi tiết phiếu nhận hàng
 */
@Repository
public interface GoodsReceiptItemRepository extends JpaRepository<GoodsReceiptItem, UUID> {

    /**
     * Lấy chi tiết theo phiếu nhận hàng
     */
    @Query("SELECT i FROM GoodsReceiptItem i WHERE i.goodsReceiptNote.id = :receiptId")
    List<GoodsReceiptItem> findByGoodsReceiptNoteId(@Param("receiptId") UUID receiptId);

    /**
     * Lấy chi tiết theo loại bình (inventory)
     */
    @Query("SELECT i FROM GoodsReceiptItem i WHERE i.inventory.id = :inventoryId")
    List<GoodsReceiptItem> findByInventoryId(@Param("inventoryId") UUID inventoryId);

    /**
     * Tính tổng số lượng thiếu chưa xử lý theo đơn đặt hàng
     */
    @Query("SELECT COALESCE(SUM(i.shortQuantity), 0) FROM GoodsReceiptItem i " +
           "WHERE i.goodsReceiptNote.purchaseOrder.id = :poId " +
           "AND i.goodsReceiptNote.status = 'CONFIRMED'")
    Integer sumShortQuantityByPurchaseOrderId(@Param("poId") UUID poId);

    /**
     * Tính tổng số lượng thừa chưa xử lý theo đơn đặt hàng
     */
    @Query("SELECT COALESCE(SUM(i.extraQuantity), 0) FROM GoodsReceiptItem i " +
           "WHERE i.goodsReceiptNote.purchaseOrder.id = :poId " +
           "AND i.goodsReceiptNote.status = 'CONFIRMED'")
    Integer sumExtraQuantityByPurchaseOrderId(@Param("poId") UUID poId);
}
