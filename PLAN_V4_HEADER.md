# 🎯 PLAN PHÂN CÔNG: KIRO vs OPENCODE (v4.0)

**Dự án:** PolyGas - Hệ thống quản lý gas  
**Phiên bản:** v4.0 (Revised with Arch Decisions)  
**Ngày:** 13/12/2024  
**Căn cứ:** BPS-PolyGas-v3.docx + Architectural Decisions  
**Trạng thái:** ✅ Sẵn sàng thực hiện

---

## 🔄 CHANGELOG v3.0 → v4.0

### ✅ Sửa lỗi plan v3:
1. ✅ **Product → containerType/Inventory**: Entity đúng là `Inventory` với field `containerType`
2. ✅ **Order → CustomerOrderEntity**: Dùng tên entity chính xác
3. ✅ **ACCOUNTANT permission**: COD settlement confirm dùng permission thay vì role
4. ✅ **tokenProvider → JwtUtil**: Dùng class hiện tại
5. ✅ **Role entity → RoleDefinition**: Tránh conflict với enum `Role`
6. ✅ **@RequirePermission aspect**: Thêm task implement aspect
7. ✅ **Phase 6 → 6A/6B**: Tách Migration riêng

### ✅ Bổ sung 3 task thiếu:
8. ✅ **AuditLog**: Entity + Service + Aspect cho audit trail
9. ✅ **ApprovalPolicy**: Workflow approval động (GRN, Stocktake, etc.)
10. ✅ **DataScope**: Row-level security (SHIPPER chỉ thấy đơn của mình)

### ✅ Bổ sung migration tasks:
11. ✅ **Backfill user_roles**: Migrate từ `User.role` → bảng `user_roles`
12. ✅ **Replace 34 @PreAuthorize**: Thay bằng `@RequirePermission`
13. ✅ **Seed default roles**: OWNER + 4 roles mặc định
14. ✅ **Keep DataInitializer**: Đảm bảo seed data vẫn chạy được

### ✅ Bổ sung bảo mật:
15. ✅ **PermissionCache**: Cache permissions + invalidation
16. ✅ **Token revocation**: `tokenVersion` để thu hồi quyền ngay lập tức
17. ✅ **Masking sensitive data**: `costPrice`/`profit` theo permission

---

## 📌 MỤC LỤC

1. [Nguyên tắc phân công](#1-nguyên-tắc-phân-công)
2. [Kiến trúc phân tầng](#2-kiến-trúc-phân-tầng)
3. [**Phase 0**: Sửa lỗi critical (3-4 ngày)](#3-phase-0)
4. [**Phase 1**: Nhật ký kho (5-7 ngày)](#4-phase-1)
5. [**Phase 2**: GRN - Mua hàng (7-10 ngày)](#5-phase-2)
6. [**Phase 3**: Giao hàng + COD (10-12 ngày)](#6-phase-3)
7. [**Phase 4**: Vỏ bình (7-10 ngày)](#7-phase-4)
8. [**Phase 5**: Hóa đơn NCC (5-7 ngày)](#8-phase-5)
9. [**Phase 6A**: RBAC - Entities & Core (7-9 ngày)](#9-phase-6a)
10. [**Phase 6B**: RBAC - Migration & Security (5-7 ngày)](#10-phase-6b)
11. [Tổng kết & Timeline](#11-tổng-kết)
12. [Convention & Workflow](#12-convention)
13. [Checklist trước khi bắt đầu](#13-checklist)

---

## 1. NGUYÊN TẮC PHÂN CÔNG

### ⚡ Nguyên tắc VÀNG

```
❌ KHÔNG BAO GIỜ 2 người cùng sửa 1 file
✅ Phân chia theo layer/module độc lập
✅ Review lẫn nhau sau mỗi phase
✅ Merge code theo thứ tự đã định
```

### 👥 Phân chia trách nhiệm

| Người | Chuyên trách | Ownership |
|-------|-------------|-----------|
| **KIRO** | Backend Core | Entity, Repository, Service (business logic) |
| **OPENCODE** | API Layer | Controller, DTO, Security, Config |
| **BẠN** | Điều phối | UAT Test, Quyết định nghiệp vụ, Merge code |

### 📂 Package ownership

```
src/main/java/poly/duantn/
├── entity/              ← KIRO (100%)
├── repository/          ← KIRO (100%)
├── service/             ← KIRO (100%)
│   ├── interface/
│   └── impl/
├── controller/          ← OPENCODE (100%)
├── dto/                 ← OPENCODE (100%)
├── config/              ← OPENCODE (100%)
├── security/            ← OPENCODE (100%)
├── exception/           ← OPENCODE (100%)
└── aspect/              ← OPENCODE (100%) - Phase 6B
```

### 🚫 File cấm động

| File | Owner | Lý do |
|------|-------|-------|
| `pom.xml` | OPENCODE | Dependency management |
| `application.properties` | OPENCODE | Runtime config |
| `DuAnTnApplication.java` | KIRO | Main class |
| `DataInitializer.java` | KIRO | Seed data script |

**Muốn sửa file cấm → Tạo task riêng + thông báo người kia**

---

## 2. KIẾN TRÚC PHÂN TẦNG

```
┌────────────────────────────────────┐
│   FRONTEND (Vue 3) - Làm sau      │
└────────────────────────────────────┘
              ↓ HTTP
┌────────────────────────────────────┐
│   CONTROLLER - OPENCODE            │ ← REST API
│   @RestController, @RequirePermission
└────────────────────────────────────┘
              ↓
┌────────────────────────────────────┐
│   DTO - OPENCODE                   │ ← Request/Response
│   @Data, @Valid, Masking           │
└────────────────────────────────────┘
              ↓
┌────────────────────────────────────┐
│   SERVICE - KIRO                   │ ← Business Logic
│   @Service, @Transactional         │
│   + AuditLog, ApprovalPolicy       │
└────────────────────────────────────┘
              ↓
┌────────────────────────────────────┐
│   REPOSITORY - KIRO                │ ← Data Access
│   JpaRepository, @Query, DataScope │
└────────────────────────────────────┘
              ↓
┌────────────────────────────────────┐
│   ENTITY - KIRO                    │ ← Database Model
│   @Entity, @Table                  │
└────────────────────────────────────┘
              ↓
        [DATABASE]
```

**Quy tắc giao tiếp:**
- Controller → Service: Gọi method, nhận result
- Service → Repository: CRUD operations
- **KHÔNG** Controller → Repository trực tiếp
- **KHÔNG** Service → Controller

---

## 3. ARCHITECTURAL DECISIONS

🔗 **Chi tiết:** `docs/ARCHITECTURAL_DECISIONS.md`

### Tóm tắt:

1. ✅ **1 KHO DUY NHẤT** → Entity `Inventory` không cần `warehouseId`
2. ✅ **SINGLE TENANT** → Không cần `tenantId`, `TenantContext`
3. ✅ **OWNER = SUPER_ROLE** → Enum `Role.OWNER`, 3 rules bảo vệ hard-coded

**Impact:**
- Giảm 25% code boilerplate
- Giảm 40% complexity
- Tăng tốc Phase 0-5

---

