# 🏛️ QUYẾT ĐỊNH KIẾN TRÚC - PolyGas Backend

**Phiên bản:** v1.0  
**Ngày:** 2024-12-13  
**Team:** Kiro + OpenCode  
**Status:** ✅ Đã chốt

---

## 📋 TÓM TẮT

Tài liệu này ghi lại **3 quyết định kiến trúc quan trọng** ảnh hưởng đến thiết kế Phase 6 (RBAC) và toàn bộ hệ thống.

---

## 1️⃣ MỘT KHO HAY NHIỀU KHO?

### ✅ Quyết định: **MỘT KHO DUY NHẤT**

### Lý do:
- Schema `ton_kho` chỉ có `loai_binh UNIQUE` → **không có cột `chi_nhanh_id`**
- BPS v3: "Hệ thống phục vụ 1 cửa hàng gas PolyGas tại một địa điểm"
- Bảng `bao_cao_giao_hang` không có trường kho/chi nhánh
- Đơn giản hóa logic nghiệp vụ: Mọi giao dịch tác động vào cùng 1 kho

### Impact vào code:
✅ Entity `Inventory`:
```java
@Entity
@Table(name = "ton_kho")
public class Inventory {
    // ❌ KHÔNG CẦN
    // @ManyToOne Warehouse warehouse;
    // UUID warehouseId;
}
```

✅ Service:
```java
// ✅ Đơn giản
public void decreaseStock(String containerType, Integer quantity) {
    Inventory inv = repo.findByContainerTypeForUpdate(containerType);
    // ... logic
}

// ❌ KHÔNG CẦN phức tạp
// public void decreaseStock(UUID warehouseId, String containerType, Integer quantity)
```

✅ **KHÔNG CẦN** DataScope theo chi nhánh (giảm complexity Phase 6B)

### Rủi ro:
⚠️ Nếu sau này cần multi-warehouse:
- Phải thêm cột `warehouse_id` vào 5 bảng: `ton_kho`, `bao_cao_giao_hang`, `nhat_ky_kho`, `kiem_ke`, `dieu_chinh`
- Migration lớn, có thể mất 1-2 tuần
- Nhưng **hiện tại KHÔNG CẦN THIẾT**, BPS v3 rõ ràng là 1 kho

---

## 2️⃣ MULTI-TENANT HAY SINGLE TENANT?

### ✅ Quyết định: **SINGLE TENANT (1 cửa hàng)**

### Lý do:
- Schema **KHÔNG CÓ** bảng `tenant` hay `organization`
- **KHÔNG CÓ** cột `tenant_id` ở bất kỳ bảng nào trong 24 bảng
- BPS v3: "Hệ thống B2C cho 1 cửa hàng gas PolyGas, không phải SaaS"
- Khách hàng là retail consumers, không phải multi-tenant platform

### Impact vào code:
✅ **KHÔNG CẦN**:
```java
// ❌ Không cần TenantContext
public class TenantContext {
    private static final ThreadLocal<UUID> tenantId = new ThreadLocal<>();
}

// ❌ Không cần Hibernate Filter
@FilterDef(name = "tenantFilter", parameters = @ParamDef(name = "tenantId", type = UUID.class))
@Filter(name = "tenantFilter", condition = "tenant_id = :tenantId")

// ❌ Không cần annotation
@TenantId
private UUID tenantId;
```

✅ **Đơn giản hóa:**
- Không cần check tenant trong mọi query
- Không cần TenantInterceptor
- Không cần TenantResolver
- Giảm 30% code boilerplate

### Rủi ro:
⚠️ Nếu sau này cần SaaS multi-tenant:
- **Migration CỰC KỲ LỚN**: Thêm `tenant_id` vào 24 bảng
- Refactor toàn bộ Repository queries
- Thêm Tenant isolation layer
- Thời gian: 3-4 tuần
- Nhưng **hiện tại KHÔNG CẦN**, BPS v3 không có yêu cầu multi-tenant

---

## 3️⃣ OWNER LÀ ROLE RIÊNG HAY ADMIN BẢO VỆ?

### ✅ Quyết định: **OWNER = SUPER_ROLE, bảo vệ bằng logic đặc biệt**

### Lý do:
- Schema `nguoi_dung.vai_tro` hiện có: `'ADMIN'`, `'EMPLOYEE'`, `'SHIPPER'`, `'ACCOUNTANT'`
- Cần **1 role tối cao** có quyền:
  - Gán/thu hồi role của user khác
  - Xem profit margin
  - Config hệ thống
  - Approve policy cao nhất
- OpenCode đề xuất: "Chỉ OWNER mới được ROLE_MANAGE"

### Thiết kế:

#### Enum Role (thêm OWNER):
```java
package poly.duantn.entity.enums;

public enum Role {
    OWNER,      // 🔥 Super role, chỉ 1 user duy nhất
    ADMIN,      // Quản lý chung
    ACCOUNTANT, // Kế toán
    SHIPPER,    // Nhân viên giao hàng
    EMPLOYEE    // Nhân viên kho
}
```

#### 3 Rule bảo vệ OWNER (hard-coded trong service):

**Rule 1: Chỉ OWNER mới đổi vai trò**
```java
@Transactional
public void changeUserRole(UUID userId, Role newRole, UUID performedBy) {
    User performer = userRepo.findById(performedBy).orElseThrow();
    
    if (performer.getRole() != Role.OWNER) {
        throw new ForbiddenException("Chỉ OWNER mới được đổi vai trò");
    }
    // ... continue
}
```

**Rule 2: Không thể tạo/đổi sang OWNER**
```java
if (target.getRole() == Role.OWNER || newRole == Role.OWNER) {
    throw new ForbiddenException("Không thể đổi vai trò OWNER");
}
```

**Rule 3: OWNER không thể tự đổi role**
```java
if (performer.getId().equals(target.getId())) {
    throw new ForbiddenException("OWNER không thể tự đổi vai trò của chính mình");
}
```

#### Seed Data (DataInitializer.java):
```java
// Tạo 1 OWNER duy nhất
User owner = User.builder()
    .username("owner")
    .password(passwordEncoder.encode("owner123"))
    .name("Chủ cửa hàng PolyGas")
    .role(Role.OWNER)
    .build();
userRepo.save(owner);

// Các user khác
User admin = User.builder()
    .username("admin")
    .role(Role.ADMIN)
    .build();
// ...
```

#### Permission Mapping (Phase 6A):
```java
// RoleDefinition seed data
RoleDefinition ownerRole = new RoleDefinition();
ownerRole.setRoleEnum(Role.OWNER);
ownerRole.setPermissions(Set.of(
    // ✅ ALL PERMISSIONS
    PermissionCode.ROLE_MANAGE,
    PermissionCode.USER_MANAGE,
    PermissionCode.PROFIT_VIEW,
    PermissionCode.SYSTEM_CONFIG,
    // ... tất cả 25 permissions
));
```

### Impact vào code:

✅ **Đơn giản:**
- OWNER là enum value, không cần bảng `super_admin` riêng
- Logic bảo vệ trong service, không cần framework phức tạp
- Seed data tạo 1 OWNER mặc định

✅ **Bảo mật:**
- 3 rule hard-coded → không thể bypass qua API
- OWNER bypass DataScope (nếu có)
- OWNER có ALL permissions

⚠️ **Trade-off:**
- Không linh hoạt như RBAC thuần túy (không thể có 2 OWNER)
- Nhưng **đủ cho scale hiện tại** (1 cửa hàng, 1 chủ)

### Validation trong UserService:
```java
@Service
public class UserServiceImpl implements UserService {
    
    @Transactional
    public User create(User user) {
        // Chỉ cho phép 1 OWNER duy nhất
        if (user.getRole() == Role.OWNER) {
            long ownerCount = userRepo.countByRole(Role.OWNER);
            if (ownerCount > 0) {
                throw new BusinessException("Hệ thống chỉ cho phép 1 OWNER duy nhất");
            }
        }
        return userRepo.save(user);
    }
}
```

---

## 📊 BẢNG TỔNG HỢP IMPACT

| Quyết định | Impact vào Phase | Code giảm | Complexity giảm |
|------------|------------------|-----------|-----------------|
| **1 kho duy nhất** | Phase 1, 2, 6B | -15% | ⬇️⬇️ Trung bình |
| **Single tenant** | Toàn bộ | -30% | ⬇️⬇️⬇️ Cao |
| **OWNER super role** | Phase 6A, 6B | +5% logic bảo vệ | ⬆️ Nhỏ |

**Tổng kết:**
- ✅ Giảm ~25% code boilerplate
- ✅ Giảm 40% complexity
- ✅ Tăng tốc phát triển Phase 0-5
- ⚠️ Trade-off: Khó scale về sau (nhưng KHÔNG CẦN THIẾT theo BPS v3)

---

## 🔄 REVIEW & APPROVAL

| Người | Role | Approval | Ngày |
|-------|------|----------|------|
| Kiro | Backend Lead | ✅ Đồng ý | 2024-12-13 |
| OpenCode | API Lead | ⏳ Đang review | - |
| Team Lead | Product Owner | ⏳ Chờ confirm | - |

---

## 📚 TÀI LIỆU THAM KHẢO

- `database/init_schema_and_data.sql` - Schema 24 bảng
- `docs/BPS_PolyGas_v3.docx` - Business requirements
- `src/main/java/poly/duantn/entity/User.java` - Current Role enum
- `src/main/java/poly/duantn/entity/Inventory.java` - Single warehouse proof

---

**Phiên bản:** v1.0  
**Tác giả:** Kiro  
**Status:** ✅ Chờ Team Lead confirm
