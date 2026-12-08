package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Customer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    /**
     * Tra cứu khách hàng siêu tốc O(1) qua mã băm chuẩn hóa tên
     */
    Optional<Customer> findByNameHash(String nameHash);

    /**
     * Kiểm tra tên khách hàng đã tồn tại hay chưa (chống tạo trùng)
     */
    boolean existsByNameHash(String nameHash);

    /**
     * Tìm khách hàng theo số điện thoại
     */
    Optional<Customer> findByPhone(String phone);

    /**
     * Tìm toàn bộ hồ sơ khách hàng trùng số điện thoại (an toàn khi danh bạ cũ chưa có UNIQUE constraint)
     */
    List<Customer> findAllByPhone(String phone);

    /**
     * Tìm kiếm khách hàng theo tên (hỗ trợ tìm gần đúng)
     */
    List<Customer> findByNameContainingIgnoreCase(String name);

    /**
     * Tìm kiếm khách hàng theo số điện thoại hoặc địa chỉ
     */
    List<Customer> findByPhoneContainingOrAddressContainingIgnoreCase(String phone, String address);

    /**
     * Tìm hồ sơ khách hàng theo ID tài khoản đăng nhập (User)
     */
    Optional<Customer> findByUserId(UUID userId);

    /**
     * Tìm hồ sơ khách hàng theo username tài khoản đăng nhập
     */
    Optional<Customer> findByUserUsername(String username);

    /**
     * Lấy danh sách khách hàng đang nợ vỏ rỗng (> 0), sắp giảm dần theo số vỏ nợ
     */
    List<Customer> findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(Integer minQty);
}

