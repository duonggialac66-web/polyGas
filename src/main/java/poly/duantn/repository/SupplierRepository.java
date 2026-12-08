package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Supplier;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    /**
     * Lấy danh sách nhà cung cấp đang hoạt động
     */
    List<Supplier> findByIsActiveTrue();

    /**
     * Lấy danh sách nhà cung cấp đang hoạt động sắp xếp theo tên
     */
    List<Supplier> findByIsActiveTrueOrderByNameAsc();

    /**
     * Tìm nhà cung cấp theo tên (không phân biệt hoa thường)
     */
    Optional<Supplier> findByNameIgnoreCase(String name);

    /**
     * Kiểm tra tên nhà cung cấp đã tồn tại hay chưa
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Tìm nhà cung cấp theo mã số thuế
     */
    Optional<Supplier> findByTaxCode(String taxCode);

    /**
     * Lấy danh sách nhà cung cấp đang nợ vỏ rỗng (> 0), sắp giảm dần theo số vỏ nợ
     */
    List<Supplier> findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(Integer minQty);
}
