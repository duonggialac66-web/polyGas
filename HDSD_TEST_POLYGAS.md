# HƯỚNG DẪN SỬ DỤNG VÀ PHÂN CÔNG KIỂM THỬ HỆ THỐNG POLYGAS

**Dự án:** PolyGas - Hệ thống quản lý gas  
**Phiên bản:** 1.0  
**Ngày tạo:** 13/12/2024  
**Nhóm kiểm thử:** 4 thành viên (Nghĩa, Nhật Anh, Phúc, Hảo)

---

## MỤC LỤC

1. [Tổng quan về kiểm thử](#1-tổng-quan-về-kiểm-thử)
2. [Công nghệ và Framework](#2-công-nghệ-và-framework)
3. [Cấu trúc dự án kiểm thử](#3-cấu-trúc-dự-án-kiểm-thử)
4. [Phân công nhiệm vụ](#4-phân-công-nhiệm-vụ)
5. [Module 1 - Nghĩa: Xác thực và Phân quyền](#5-module-1---nghĩa-xác-thực-và-phân-quyền)
6. [Module 2 - Nhật Anh: Quản lý kho và GRN](#6-module-2---nhật-anh-quản-lý-kho-và-grn)
7. [Module 3 - Phúc: Đơn hàng và Giao hàng](#7-module-3---phúc-đơn-hàng-và-giao-hàng)
8. [Module 4 - Hảo: Vỏ bình và Thanh toán](#8-module-4---hảo-vỏ-bình-và-thanh-toán)
9. [Integration Tests - Toàn bộ nhóm](#9-integration-tests---toàn-bộ-nhóm)
10. [Hướng dẫn chạy test](#10-hướng-dẫn-chạy-test)
11. [Checklist và Nghiệm thu](#11-checklist-và-nghiệm-thu)

---

## 1. TỔNG QUAN VỀ KIỂM THỬ

### 1.1. Mục tiêu kiểm thử

Hệ thống kiểm thử PolyGas được thiết kế để:

- ✅ **Kiểm thử nghiệp vụ end-to-end**: Từ nhập kho → bán hàng → giao hàng → thanh toán
- ✅ **Kiểm thử bảo mật**: RBAC với 120+ permission codes, data scope enforcement
- ✅ **Kiểm thử tính toàn vẹn dữ liệu**: Idempotency, pessimistic locking, audit trail
- ✅ **Kiểm thử tích hợp**: GRN → Stock update, Order completion → Payment + Cylinder
- ✅ **Kiểm thử hiệu năng**: Concurrent operations, database locking

### 1.2. Phạm vi kiểm thử

| Thành phần | Số lượng API | Trạng thái |
|------------|--------------|------------|
| Authentication & Authorization | 15 endpoints | ✅ Có test |
| Inventory & GRN | 20 endpoints | ✅ Có test |
| Customer Orders & Delivery | 18 endpoints | ✅ Có test |
| Cylinder & Payment | 16 endpoints | ✅ Có test |
| **Tổng cộng** | **69 endpoints** | **18 test classes** |

### 1.3. Phương pháp kiểm thử

- **Framework**: TestNG 7.10.2
- **API Testing**: REST Assured 5.4.0
- **Database**: H2 (test), MS SQL Server (production)
- **Coverage**: Unit tests (JUnit/Mockito) + Integration tests (TestNG)
- **CI/CD**: Maven Surefire plugin tích hợp

[INSERT SCREENSHOT HERE: TestNG suite configuration trong Eclipse/IntelliJ]

---

## 2. CÔNG NGHỆ VÀ FRAMEWORK

### 2.1. TestNG Framework

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.testng</groupId>
    <artifactId>testng</artifactId>
    <version>7.10.2</version>
    <scope>test</scope>
</dependency>
```

**Ưu điểm TestNG so với JUnit**:
- ✅ Hỗ trợ parallel execution
- ✅ Data providers cho parameterized tests
- ✅ Test dependencies (`dependsOnMethods`)
- ✅ Flexible test ordering (`priority`)
- ✅ Grouping và suite management

### 2.2. REST Assured

```xml
<dependency>
    <groupId>io.rest-assured</groupId>
    <artifactId>rest-assured</artifactId>
    <version>5.4.0</version>
    <scope>test</scope>
</dependency>
```

**Ví dụ sử dụng**:

```java
Response response = authenticatedRequest()
    .body(requestData)
    .post("/api/v1/customer-orders");

assertSuccess(response);
UUID orderId = extractUuidFromResponse(response, "data.id");
```

### 2.3. Cấu trúc TestNG Suite

```xml
<!-- testng-suite.xml -->
<suite name="PolyGas Test Suite" parallel="none" verbose="1">
    <test name="Module 1 - Authentication & Authorization">
        <classes>
            <class name="poly.duantn.testng.module1.AuthenticationFlowTest"/>
            <class name="poly.duantn.testng.module1.RolePermissionTest"/>
            <class name="poly.duantn.testng.module1.DataScopeTest"/>
            <class name="poly.duantn.testng.module1.AuditLogTest"/>
        </classes>
    </test>
    <!-- 3 modules khác... -->
</suite>
```

[INSERT SCREENSHOT HERE: testng-suite.xml structure]

---

## 3. CẤU TRÚC DỰ ÁN KIỂM THỬ

### 3.1. Cây thư mục

```
src/test/java/poly/duantn/
├── testng/
│   ├── BaseTestNG.java           ← Base class cho tất cả tests
│   ├── module1/
│   │   ├── AuthenticationFlowTest.java
│   │   ├── RolePermissionTest.java
│   │   ├── DataScopeTest.java
│   │   └── AuditLogTest.java
│   ├── module2/
│   │   ├── InventoryTransactionTest.java
│   │   ├── GoodsReceiptFlowTest.java
│   │   ├── StockIntegrityTest.java
│   │   └── StockTakeTest.java
│   ├── module3/
│   │   ├── CustomerOrderFlowTest.java
│   │   ├── DeliveryReportTest.java
│   │   ├── OrderCompletionTest.java
│   │   └── CODPaymentTest.java
│   ├── module4/
│   │   ├── CylinderManagementTest.java
│   │   ├── CashSettlementTest.java
│   │   ├── InvoiceGenerationTest.java
│   │   └── PaymentFlowTest.java
│   └── integration/
│       ├── EndToEndOrderFlowTest.java
│       ├── PurchaseOrderToGoodsReceiptTest.java
│       └── ApprovalWorkflowTest.java
```

### 3.2. BaseTestNG Class

Lớp cơ sở cung cấp:

- ✅ Spring Boot test context
- ✅ Authentication helpers (loginAs)
- ✅ REST Assured utilities
- ✅ Common assertions
- ✅ Test data generators

**Ví dụ sử dụng**:

```java
public class MyTest extends BaseTestNG {
    @Test
    public void testSomething() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response response = authenticatedRequest()
            .get("/api/v1/users");
        
        assertSuccess(response);
    }
}
```

[INSERT SCREENSHOT HERE: BaseTestNG class trong IDE]

---

## 4. PHÂN CÔNG NHIỆM VỤ

### 4.1. Bảng phân công tổng quan

| Module | Người phụ trách | Số test classes | Số test cases | Thời gian ước tính |
|--------|-----------------|-----------------|---------------|-------------------|
| **Module 1: Authentication & Authorization** | Nghĩa | 4 | 40 | 3 ngày |
| **Module 2: Inventory & GRN** | Nhật Anh | 4 | 40 | 3 ngày |
| **Module 3: Order & Delivery** | Phúc | 4 | 40 | 3 ngày |
| **Module 4: Cylinder & Payment** | Hảo | 4 | 40 | 3 ngày |
| **Integration Tests** | Toàn nhóm | 3 | 30 | 2 ngày |
| **TỔNG** | **4 người** | **18** | **190** | **14 ngày** |

### 4.2. Workflow làm việc

```
┌─────────────────────────────────────────────────────────────┐
│ 1. Setup môi trường test (Day 1)                            │
│    - Cài đặt dependencies                                   │
│    - Chạy thử BaseTestNG                                    │
│    - Tạo test data trong database                           │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│ 2. Viết và chạy test theo module (Day 2-5)                 │
│    - Mỗi người làm module của mình                          │
│    - Daily standup: báo cáo tiến độ                         │
│    - Code review lẫn nhau                                   │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│ 3. Integration tests (Day 6-7)                             │
│    - Toàn nhóm cùng làm 3 test cases tích hợp              │
│    - Fix bugs phát hiện trong quá trình test               │
└─────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────┐
│ 4. Chạy full regression và report (Day 8)                  │
│    - Chạy toàn bộ 190 test cases                           │
│    - Tạo test report (HTML/PDF)                             │
│    - Báo cáo bugs lên Jira/Redmine                          │
└─────────────────────────────────────────────────────────────┘
```

### 4.3. Quy tắc làm việc

| Quy tắc | Mô tả |
|---------|-------|
| ✅ **Code convention** | Tuân thủ Java naming convention, comment rõ ràng |
| ✅ **Test naming** | TC-{MODULE}-{NUMBER}: {Description} |
| ✅ **Git branch** | test/{module-name}/{feature} |
| ✅ **Commit message** | "test: add TC-MODULE-001 - Description" |
| ✅ **PR review** | Ít nhất 1 người review trước khi merge |
| ✅ **Daily report** | Gửi tiến độ vào Slack/Teams hàng ngày |

[INSERT SCREENSHOT HERE: Git workflow với test branches]

---

## 5. MODULE 1 - NGHĨA: XÁC THỰC VÀ PHÂN QUYỀN

### 5.1. Tổng quan Module 1

**Mục tiêu**: Kiểm thử hệ thống xác thực JWT và RBAC (Role-Based Access Control)

**Phạm vi**:
- Authentication flow (login, logout, token validation)
- Role & Permission management
- Data Scope enforcement (SHIPPER chỉ thấy đơn của mình)
- Audit Log tracking

### 5.2. Danh sách Test Classes

#### 5.2.1. AuthenticationFlowTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-AUTH-001 | Login với credentials hợp lệ | Trả về JWT token hợp lệ |
| TC-AUTH-002 | Login với mật khẩu sai | 401 Unauthorized |
| TC-AUTH-003 | Login với username không tồn tại | 401 Unauthorized |
| TC-AUTH-004 | Truy cập endpoint được bảo vệ với token hợp lệ | 200 OK + data |
| TC-AUTH-005 | Truy cập endpoint được bảo vệ không có token | 401 Unauthorized |
| TC-AUTH-006 | Truy cập với token không hợp lệ/hết hạn | 401 Unauthorized |
| TC-AUTH-007 | JWT token chứa thông tin user đúng | username, role có trong token |
| TC-AUTH-008 | Nhiều session đăng nhập cùng lúc | Cả 2 token đều hoạt động |
| TC-AUTH-009 | Login với các role khác nhau | OWNER, ADMIN, SHIPPER, CUSTOMER |
| TC-AUTH-010 | Token version invalidation sau khi đổi role | Token cũ bị từ chối |

**Ví dụ code test**:

```java
@Test(priority = 1, description = "TC-AUTH-001: Login with valid credentials")
public void testLoginSuccess() {
    Map<String, String> credentials = new HashMap<>();
    credentials.put("username", ADMIN_USERNAME);
    credentials.put("password", ADMIN_PASSWORD);

    Response response = publicRequest()
        .body(credentials)
        .post("/api/v1/auth/login");

    assertSuccess(response);
    assertNotNull(response.jsonPath().getString("data.token"), 
        "JWT token should be returned on successful login");
}
```

[INSERT SCREENSHOT HERE: Test TC-AUTH-001 passed trong TestNG result]

#### 5.2.2. RolePermissionTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-ROLE-001 | Get all roles as OWNER | Trả về danh sách roles (OWNER, ADMIN, WAREHOUSE...) |
| TC-ROLE-002 | Get permission catalog | 120+ permission codes |
| TC-ROLE-003 | Tạo custom role mới | Role mới được tạo với permissions |
| TC-ROLE-004 | Cập nhật permissions của role | Permissions được cập nhật |
| TC-ROLE-005 | Gán role cho user | UserRole được tạo với validFrom/validTo |
| TC-ROLE-006 | Non-OWNER không thể gán role OWNER | 403 Forbidden |
| TC-ROLE-007 | Không thể xóa protected system roles | 400/403 |
| TC-ROLE-008 | Thu hồi role của user | Role bị revoke, user mất quyền |
| TC-ROLE-009 | User có nhiều role → permissions = union | Hợp quyền từ tất cả roles |
| TC-ROLE-010 | Role có validFrom/validTo temporal | Role chưa active nếu validFrom > now |

**Business flow diagram**:

```
┌──────────────┐
│ OWNER        │
│ creates role │
└──────┬───────┘
       │
       ↓
┌──────────────────────┐
│ Define permissions   │
│ (from catalog)       │
└──────┬───────────────┘
       │
       ↓
┌──────────────────────┐
│ Assign to user       │
│ (validFrom/validTo)  │
└──────┬───────────────┘
       │
       ↓
┌──────────────────────┐
│ User gets effective  │
│ permissions (union)  │
└──────────────────────┘
```

[INSERT SCREENSHOT HERE: Permission catalog API response]

#### 5.2.3. DataScopeTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-SCOPE-001 | SHIPPER chỉ thấy đơn hàng của mình | Chỉ trả về assigned orders |
| TC-SCOPE-002 | SHIPPER không thấy đơn của shipper khác | 403/404 |
| TC-SCOPE-003 | SHIPPER không update đơn của người khác | 403 Forbidden |
| TC-SCOPE-004 | SALES chỉ thấy customer trong portfolio | Chỉ trả về portfolio customers |
| TC-SCOPE-005 | OWNER có STORE_ALL scope | Thấy tất cả dữ liệu |
| TC-SCOPE-006 | ADMIN có STORE_ALL scope | Thấy tất cả dữ liệu |
| TC-SCOPE-007 | EMPLOYEE với OWN_CREATED scope | Chỉ thấy records mình tạo |
| TC-SCOPE-008 | Không bypass scope bằng URL manipulation | 403/404 khi truy cập ID ngoài scope |
| TC-SCOPE-009 | WAREHOUSE scope cho inventory | Truy cập tất cả inventory |
| TC-SCOPE-010 | Data scope update ngay sau role change | Cache invalidation hoạt động |

**Data Scope Matrix**:

| Role | Permission | Scope | Giải thích |
|------|-----------|-------|-----------|
| SHIPPER | DELIVERY_REPORT_VIEW | ASSIGNED_RECORDS | Chỉ thấy deliveries được phân công |
| SALES | CUSTOMER_VIEW | CUSTOMER_PORTFOLIO | Chỉ thấy customers trong portfolio |
| EMPLOYEE | SALES_ORDER_VIEW | OWN_CREATED | Chỉ thấy orders mình tạo |
| OWNER/ADMIN | * | STORE_ALL | Thấy tất cả |

[INSERT SCREENSHOT HERE: Data scope filtering in action]

#### 5.2.4. AuditLogTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-AUDIT-001 | Audit log created for user creation | Log có actorUsername, entityType=USER |
| TC-AUDIT-002 | Audit log created for role assignment | Log có actionCode=ROLE_ASSIGN |
| TC-AUDIT-003 | Audit log created for inventory adjustment | Log có before/after quantity |
| TC-AUDIT-004 | Audit log includes before/after JSON | beforeJson, afterJson không null |
| TC-AUDIT-005 | Audit logs không thể sửa | PUT /audit-logs/{id} → 403/405 |
| TC-AUDIT-006 | Audit logs không thể xóa | DELETE /audit-logs/{id} → 403/405 |
| TC-AUDIT-007 | Audit log for price change | Log có entity=INVENTORY, action=PRICE_UPDATE |
| TC-AUDIT-008 | Audit log includes correlation ID | Các operations liên quan có cùng correlationId |
| TC-AUDIT-009 | Query audit logs by date range | Trả về logs trong khoảng thời gian |
| TC-AUDIT-010 | Only authorized users view audit logs | EMPLOYEE → 403, OWNER → 200 |

**Audit Log Entity Structure**:

```json
{
  "id": "uuid",
  "actorUserId": "uuid",
  "actorUsername": "admin",
  "actionCode": "USER_CREATE",
  "entityType": "USER",
  "entityId": "uuid",
  "beforeJson": "{...}",
  "afterJson": "{...}",
  "reason": "Tạo user mới",
  "occurredAt": "2024-12-15T10:30:00",
  "source": "API",
  "correlationId": "uuid"
}
```

[INSERT SCREENSHOT HERE: Audit log API response với before/after JSON]

### 5.3. API Endpoints cho Module 1

| Method | Endpoint | Permission Required |
|--------|----------|---------------------|
| POST | /api/v1/auth/login | (public) |
| GET | /api/v1/auth/me | (authenticated) |
| GET | /api/v1/roles | ROLE_VIEW |
| POST | /api/v1/roles | ROLE_CREATE |
| PUT | /api/v1/roles/{id} | ROLE_UPDATE |
| GET | /api/v1/permissions | PERMISSION_CATALOG_VIEW |
| POST | /api/v1/users/{id}/roles | ROLE_ASSIGN |
| DELETE | /api/v1/users/{id}/roles/{roleId} | ROLE_ASSIGN |
| GET | /api/v1/audit-logs | AUDIT_LOG_VIEW |
| GET | /api/v1/audit-logs/{id} | AUDIT_LOG_VIEW |

### 5.4. Checklist nghiệm thu Module 1 (Nghĩa)

- [ ] 40 test cases đều passed
- [ ] Code coverage >= 70% cho security package
- [ ] Screenshot tất cả test results
- [ ] Document bugs phát hiện (nếu có)
- [ ] Code review bởi Nhật Anh
- [ ] Merge vào branch `test/module1`

[INSERT SCREENSHOT HERE: TestNG HTML report cho Module 1]

---

## 6. MODULE 2 - NHẬT ANH: QUẢN LÝ KHO VÀ GRN

### 6.1. Tổng quan Module 2

**Mục tiêu**: Kiểm thử quản lý tồn kho, nhật ký kho, và phiếu nhận hàng (GRN)

**Phạm vi**:
- Inventory transaction logging (nhat_ky_kho)
- Goods Receipt Note complete flow (create → count → inspect → confirm)
- Stock integrity (pessimistic locking, idempotency)
- Stocktake (inventory counting)

### 6.2. Danh sách Test Classes

#### 6.2.1. InventoryTransactionTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-INV-001 | Transaction created for stock increase | InventoryTransaction có type=IMPORT |
| TC-INV-002 | Transaction includes before/after quantity | beforeQty, afterQty, quantity đều có |
| TC-INV-003 | Transaction records reference type and ID | referenceType (PO/GRN/ORDER), referenceId |
| TC-INV-004 | Idempotency prevents duplicate transactions | Cùng key → cùng result, không tăng 2 lần |
| TC-INV-005 | Transaction records performer username | performedBy = current username |
| TC-INV-006 | Query transactions by date range | Trả về transactions trong khoảng thời gian |
| TC-INV-007 | Query transactions by type | IMPORT, EXPORT, ADJUST, RETURN_IN, RETURN_OUT |
| TC-INV-008 | Transaction direction indicates IN or OUT | direction = "IN" hoặc "OUT" |
| TC-INV-009 | Negative quantity change not allowed | 400 Bad Request |
| TC-INV-010 | Transaction pagination works correctly | page, size, totalElements đúng |

**Business flow diagram**:

```
┌─────────────────────┐
│ ANY STOCK CHANGE    │
│ (GRN/Order/Adjust)  │
└──────────┬──────────┘
           │
           ↓
┌─────────────────────────────┐
│ InventoryService.increase() │
│ or decrease() or adjust()   │
└──────────┬──────────────────┘
           │
           ↓
┌────────────────────────────────┐
│ 1. Lock inventory row          │
│ 2. Check sufficient stock      │
│ 3. Update fullQuantity         │
│ 4. Create InventoryTransaction │
│ 5. Commit transaction          │
└────────────────────────────────┘
```

[INSERT SCREENSHOT HERE: InventoryTransaction entity diagram]

#### 6.2.2. GoodsReceiptFlowTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-GRN-001 | Create GRN from approved PO | GRN status = DRAFT |
| TC-GRN-002 | Count received goods | Status = COUNTING, actualQuantity ghi nhận |
| TC-GRN-003 | Inspect goods quality | Status = INSPECTED, good/damaged/short ghi nhận |
| TC-GRN-004 | Confirm GRN and update stock | Status = CONFIRMED, stock tăng goodQuantity |
| TC-GRN-005 | Cannot confirm GRN twice | 400 Bad Request |
| TC-GRN-006 | GRN creates inventory transaction | InventoryTransaction có referenceType=GOODS_RECEIPT |
| TC-GRN-007 | Cancel GRN before confirmation | Status = CANCELLED |
| TC-GRN-008 | Cannot modify confirmed GRN | 400/403 |
| TC-GRN-009 | GRN discrepancy tracking | shortQuantity, damagedQuantity được lưu |
| TC-GRN-010 | Query GRNs by status and date | Trả về GRNs theo filter |

**GRN State Machine**:

```
  DRAFT
    │
    ↓ (count)
 COUNTING
    │
    ↓ (inspect)
 INSPECTED
    │
    ├─→ (confirm) → CONFIRMED ✅
    │
    └─→ (cancel) → CANCELLED ❌
```

[INSERT SCREENSHOT HERE: GRN flow với count/inspect/confirm]

#### 6.2.3. StockIntegrityTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-STOCK-001 | Pessimistic lock prevents race condition | Sequential updates không bị mất update |
| TC-STOCK-002 | Cannot decrease stock below zero | 400 Bad Request |
| TC-STOCK-003 | Stock balance calculation is correct | fullQty >= 0, emptyQty >= 0 |
| TC-STOCK-004 | Insufficient stock prevents order completion | 400 với message "Không đủ tồn kho" |
| TC-STOCK-005 | Delivery report decreases full stock | fullQuantity giảm sau delivery |
| TC-STOCK-006 | Return increases empty stock | emptyQuantity tăng sau return |
| TC-STOCK-007 | GRN increases full stock | fullQuantity tăng sau GRN confirm |
| TC-STOCK-008 | Stocktake adjustment has audit trail | InventoryTransaction type=ADJUST |
| TC-STOCK-009 | Stock valuation calculation | totalValue = Σ(qty * unitPrice) |
| TC-STOCK-010 | Transaction sum equals current stock | Tổng transactions = current stock |

**Pessimistic Locking**:

```java
@Query("SELECT i FROM Inventory i WHERE i.containerType = :type " +
       "FOR UPDATE")
Inventory findByContainerTypeWithLock(String containerType);
```

[INSERT SCREENSHOT HERE: Database lock timeout log]

#### 6.2.4. StockTakeTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-STOCKTAKE-001 | Create stocktake session | Stocktake status = DRAFT |
| TC-STOCKTAKE-002 | Record counted quantities | countedQuantity được lưu |
| TC-STOCKTAKE-003 | Complete stocktake and apply adjustments | Status = COMPLETED, stock updated |
| TC-STOCKTAKE-004 | Stocktake creates adjustment transactions | InventoryTransaction type=ADJUST |
| TC-STOCKTAKE-005 | Cannot modify completed stocktake | 400 Bad Request |
| TC-STOCKTAKE-006 | Query stocktakes by status | Trả về DRAFT/COMPLETED stocktakes |
| TC-STOCKTAKE-007 | Stocktake variance reporting | systemQty vs countedQty variance |
| TC-STOCKTAKE-008 | Approval required for large discrepancies | ApprovalRequest được tạo |
| TC-STOCKTAKE-009 | Multiple users can count different sections | Concurrent stocktake sessions |
| TC-STOCKTAKE-010 | Historical stocktake comparison | Query stocktakes trong date range |

**Stocktake Variance Report**:

| Container Type | System Qty | Counted Qty | Variance | Status |
|----------------|------------|-------------|----------|--------|
| GAS_12KG | 100 | 95 | -5 | ⚠️ Short |
| GAS_45KG | 50 | 52 | +2 | ⚠️ Over |
| GAS_6KG | 200 | 200 | 0 | ✅ Match |

[INSERT SCREENSHOT HERE: Stocktake variance report]

### 6.3. API Endpoints cho Module 2

| Method | Endpoint | Permission Required |
|--------|----------|---------------------|
| GET | /api/v1/inventory | INVENTORY_VIEW |
| GET | /api/v1/inventory/transactions | INVENTORY_HISTORY_VIEW |
| POST | /api/v1/inventory/{id}/adjust | INVENTORY_ADJUST_REQUEST |
| POST | /api/v1/goods-receipts | GOODS_RECEIPT_CREATE |
| PUT | /api/v1/goods-receipts/{id}/count | GOODS_RECEIPT_COUNT |
| PUT | /api/v1/goods-receipts/{id}/inspect | GOODS_RECEIPT_INSPECT |
| POST | /api/v1/goods-receipts/{id}/confirm | GOODS_RECEIPT_CONFIRM |
| POST | /api/v1/stocktakes | STOCKTAKE_CREATE |
| PUT | /api/v1/stocktakes/{id}/count | STOCKTAKE_COUNT |
| POST | /api/v1/stocktakes/{id}/complete | INVENTORY_ADJUST_APPROVE |

### 6.4. Checklist nghiệm thu Module 2 (Nhật Anh)

- [ ] 40 test cases đều passed
- [ ] Code coverage >= 70% cho inventory & GRN packages
- [ ] Screenshot test results và GRN flow
- [ ] Document bugs phát hiện
- [ ] Code review bởi Phúc
- [ ] Merge vào branch `test/module2`

[INSERT SCREENSHOT HERE: TestNG HTML report cho Module 2]

---

## 7. MODULE 3 - PHÚC: ĐƠN HÀNG VÀ GIAO HÀNG

### 7.1. Tổng quan Module 3

**Mục tiêu**: Kiểm thử quy trình đơn hàng từ tạo → giao → hoàn thành → thanh toán COD

**Phạm vi**:
- Customer order complete flow
- Delivery report creation
- Order completion (single path via OrderCompletionService)
- COD payment & cash settlement

### 7.2. Danh sách Test Classes

#### 7.2.1. CustomerOrderFlowTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-ORDER-001 | Create customer order | Order status = PENDING |
| TC-ORDER-002 | Confirm order | Status = CONFIRMED |
| TC-ORDER-003 | Assign order to shipper | assignedEmployeeId được set |
| TC-ORDER-004 | Update order to DELIVERING | Status = DELIVERING |
| TC-ORDER-005 | Cancel order | Status = CANCELLED |
| TC-ORDER-006 | Query orders by status | Filter theo PENDING/CONFIRMED/DELIVERING/COMPLETED |
| TC-ORDER-007 | Query orders by customer | Trả về orders của customer |
| TC-ORDER-008 | Query orders by date range | Trả về orders trong khoảng thời gian |
| TC-ORDER-009 | Order total calculation | totalAmount = Σ(qty * unitPrice) |
| TC-ORDER-010 | Partial delivery support | PARTIALLY_DELIVERED status |

**Order State Machine**:

```
  PENDING
     │
     ↓ (confirm)
 CONFIRMED
     │
     ↓ (assign)
  ASSIGNED
     │
     ↓ (start delivery)
 DELIVERING
     │
     ├─→ (complete) → COMPLETED ✅
     ├─→ (partial) → PARTIALLY_DELIVERED ⚠️
     ├─→ (fail) → FAILED ❌
     └─→ (cancel) → CANCELLED ❌
```

[INSERT SCREENSHOT HERE: Order creation form]

#### 7.2.2. OrderCompletionTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-COMPLETE-001 | Complete order successfully | Status = COMPLETED |
| TC-COMPLETE-002 | Complete with partial delivery | Status = PARTIALLY_DELIVERED |
| TC-COMPLETE-003 | Complete with failed delivery | Stock returned to inventory |
| TC-COMPLETE-004 | Complete records payment | Payment entity created |
| TC-COMPLETE-005 | Complete with cylinder return | CylinderTransaction created |
| TC-COMPLETE-006 | Complete decreases full stock | fullQuantity giảm |
| TC-COMPLETE-007 | Complete increases empty stock from returns | emptyQuantity tăng |
| TC-COMPLETE-008 | Cannot complete order twice | Idempotency key prevents duplicate |
| TC-COMPLETE-009 | Order status transitions correctly | DELIVERING → COMPLETED |
| TC-COMPLETE-010 | Completion creates audit log | AuditLog có actionCode=ORDER_COMPLETE |

**OrderCompletionService Flow**:

```
┌────────────────────────────────┐
│ PUT /customer-orders/{id}      │
│     /complete                  │
└────────────┬───────────────────┘
             │
             ↓
┌────────────────────────────────────────────┐
│ OrderCompletionService.complete()          │
│                                            │
│ 1. Validate order status = DELIVERING     │
│ 2. InventoryService.decrease (with lock)  │
│ 3. CylinderService.recordReturn           │
│ 4. PaymentService.recordCollection        │
│ 5. Create DeliveryReport                  │
│ 6. Update order status = COMPLETED        │
│ 7. AuditLog                                │
└────────────────────────────────────────────┘
```

[INSERT SCREENSHOT HERE: Order completion API request/response]

#### 7.2.3. DeliveryReportTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-DELIVERY-001 | Create delivery report | DeliveryReport được tạo |
| TC-DELIVERY-002 | Delivery report decreases stock | fullQuantity giảm |
| TC-DELIVERY-003 | Record empty cylinders returned | emptyReturnedQty được lưu |
| TC-DELIVERY-004 | Record damaged cylinders | damagedEmptyQty được lưu |
| TC-DELIVERY-005 | Query delivery reports by shipper | Data scope: chỉ thấy deliveries của mình |
| TC-DELIVERY-006 | Query delivery reports by date | Filter theo deliveryDate |
| TC-DELIVERY-007 | Delivery report linked to order | customerOrderId có trong report |
| TC-DELIVERY-008 | Payment status recorded | paymentStatus = PAID/DEBT/TRANSFER |
| TC-DELIVERY-009 | Cannot modify completed report | Immutable sau khi complete |
| TC-DELIVERY-010 | Delivery report export | Export to PDF/Excel |

**DeliveryReport Entity**:

```java
@Entity
@Table(name = "bao_cao_giao_hang")
public class DeliveryReport {
    private UUID id;
    private UUID customerOrderId;  // ← TODO: convert to @ManyToOne
    private Inventory inventory;
    private Integer quantity;
    private Integer emptyReturnedQty;
    private Integer damagedEmptyQty;
    private BigDecimal actualReceived;
    private PaymentStatus paymentStatus;
    private String assignedEmployee;
    private LocalDateTime deliveredAt;
    private String notes;
}
```

[INSERT SCREENSHOT HERE: Delivery report list view]

#### 7.2.4. CODPaymentTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-COD-001 | Record COD collection | Payment collectionStatus = COLLECTED_BY_SHIPPER |
| TC-COD-002 | Submit payment to fund | collectionStatus = SUBMITTED |
| TC-COD-003 | Create cash settlement | CashSettlement được tạo |
| TC-COD-004 | Reconcile cash settlement | difference = collected - expected |
| TC-COD-005 | Confirm settlement | SettlementStatus = CONFIRMED |
| TC-COD-006 | Query payments by shipper | Data scope applied |
| TC-COD-007 | Query settlements by date | Filter theo settlementDate |
| TC-COD-008 | Handle settlement discrepancy | Shortage/excess được track |
| TC-COD-009 | Idempotency for payment recording | Cùng key → cùng payment |
| TC-COD-010 | Payment collection status flow | COLLECTED_BY_SHIPPER → SUBMITTED → RECONCILED |

**Cash Settlement Flow**:

```
┌──────────────────────┐
│ Shipper thu tiền COD │
│ trong ngày           │
└─────────┬────────────┘
          │
          ↓
┌───────────────────────────┐
│ Nộp tiền cuối ca          │
│ expectedAmount vs actual  │
└─────────┬─────────────────┘
          │
          ├─→ Đủ tiền → CONFIRMED ✅
          ├─→ Thiếu tiền → Track shortage ⚠️
          └─→ Thừa tiền → Track excess ⚠️
```

[INSERT SCREENSHOT HERE: Cash settlement reconciliation screen]

### 7.3. API Endpoints cho Module 3

| Method | Endpoint | Permission Required |
|--------|----------|---------------------|
| POST | /api/v1/customer-orders | SALES_ORDER_CREATE |
| GET | /api/v1/customer-orders | SALES_ORDER_VIEW |
| POST | /api/v1/customer-orders/{id}/confirm | SALES_ORDER_CONFIRM |
| PUT | /api/v1/customer-orders/{id}/assign | DELIVERY_ASSIGN |
| PUT | /api/v1/customer-orders/{id}/complete | DELIVERY_RESULT_UPDATE |
| GET | /api/v1/delivery-reports | DELIVERY_REPORT_VIEW |
| POST | /api/v1/payments | PAYMENT_RECORD |
| POST | /api/v1/payments/{id}/submit | PAYMENT_RECORD |
| POST | /api/v1/cash-settlements | COD_VIEW |
| POST | /api/v1/cash-settlements/{id}/confirm | COD_SETTLEMENT_CONFIRM |

### 7.4. Checklist nghiệm thu Module 3 (Phúc)

- [ ] 40 test cases đều passed
- [ ] Code coverage >= 70% cho order & delivery packages
- [ ] Screenshot order flow from create to complete
- [ ] Document bugs phát hiện
- [ ] Code review bởi Hảo
- [ ] Merge vào branch `test/module3`

[INSERT SCREENSHOT HERE: TestNG HTML report cho Module 3]

---

## 8. MODULE 4 - HẢO: VỎ BÌNH VÀ THANH TOÁN

### 8.1. Tổng quan Module 4

**Mục tiêu**: Kiểm thử quản lý vỏ bình (cylinder), thanh toán, và hóa đơn NCC

**Phạm vi**:
- Cylinder transaction (give out, return, reconcile)
- Cylinder debt tracking per customer
- Cash settlement (shortage/excess handling)
- Supplier invoice generation

### 8.2. Danh sách Test Classes

#### 8.2.1. CylinderManagementTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-CYL-001 | Record cylinder give out | CylinderTransaction type=GIVE_OUT |
| TC-CYL-002 | Record cylinder return | type=RETURN_IN, debt giảm |
| TC-CYL-003 | Query cylinder debt by customer | CylinderDebt per customer per type |
| TC-CYL-004 | Handle damaged cylinder return | condition=DAMAGED |
| TC-CYL-005 | Handle foreign cylinder | condition=FOREIGN, có tiền bù |
| TC-CYL-006 | Reconcile cylinder debt | Điều chỉnh debt về actualQuantity |
| TC-CYL-007 | Query cylinder transactions | Filter theo customer/type |
| TC-CYL-008 | Cylinder debt calculation | debt = Σ(give_out) - Σ(return_in) |
| TC-CYL-009 | Cylinder transaction idempotency | Cùng key → không tạo duplicate |
| TC-CYL-010 | Cylinder movement audit trail | AuditLog có entityType=CYLINDER_TRANSACTION |

**Cylinder Debt Entity**:

```java
@Entity
@Table(name = "cong_no_vo", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "cylinder_type"}))
public class CylinderDebt {
    private UUID id;
    private Customer customer;
    private String cylinderType;  // GAS_12KG, GAS_45KG, GAS_6KG
    private Integer debtQuantity; // Số vỏ khách đang nợ
    private LocalDateTime lastUpdated;
}
```

**Cylinder Flow Diagram**:

```
┌─────────────────┐
│ Customer mua gas │
│ nhận 10 vỏ đầy   │
└────────┬─────────┘
         │ GIVE_OUT (+10)
         ↓
┌────────────────────┐
│ CylinderDebt = 10  │
└────────┬───────────┘
         │
         ↓ (giao hàng lần sau)
┌──────────────────────┐
│ Customer trả 8 vỏ    │
│ (6 tốt + 2 hỏng)    │
└────────┬─────────────┘
         │ RETURN_IN (-8)
         ↓
┌────────────────────┐
│ CylinderDebt = 2   │
└────────────────────┘
```

[INSERT SCREENSHOT HERE: Cylinder debt tracking table]

#### 8.2.2. CashSettlementTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-SETTLE-001 | Create settlement for shipper | CashSettlement được tạo |
| TC-SETTLE-002 | Handle shortage in settlement | difference < 0 được track |
| TC-SETTLE-003 | Handle excess in settlement | difference > 0 được track |
| TC-SETTLE-004 | Confirm settlement | SettlementStatus = CONFIRMED |
| TC-SETTLE-005 | Reject settlement with reason | Status = REJECTED |
| TC-SETTLE-006 | Query settlements by status | Filter OPEN/PENDING_CONFIRM/CONFIRMED/REJECTED |
| TC-SETTLE-007 | Settlement period reporting | Report theo date range |
| TC-SETTLE-008 | Settlement linked to payments | Settlement aggregate nhiều payments |
| TC-SETTLE-009 | Cannot modify confirmed settlement | Immutable sau CONFIRMED |
| TC-SETTLE-010 | Settlement audit trail | AuditLog có entityType=CASH_SETTLEMENT |

**Settlement Status Flow**:

```
    OPEN
      │
      ↓ (shipper submit)
 PENDING_CONFIRM
      │
      ├─→ (accountant confirm) → CONFIRMED ✅
      └─→ (accountant reject) → REJECTED ❌
```

[INSERT SCREENSHOT HERE: Cash settlement confirmation screen]

#### 8.2.3. InvoiceGenerationTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-INV-001 | Create invoice from GRN | SupplierInvoice được tạo |
| TC-INV-002 | Invoice with VAT calculation | totalAmount = subtotal + VAT |
| TC-INV-003 | Multiple invoices for one GRN | 1 GRN có thể có nhiều invoices |
| TC-INV-004 | Invoice reconciliation with GRN | So sánh invoice amount vs GRN |
| TC-INV-005 | Record invoice payment | InvoiceStatus = PAID |
| TC-INV-006 | Cancel invoice | Status = CANCELLED |
| TC-INV-007 | Query invoices by supplier | Filter theo supplierId |
| TC-INV-008 | Query invoices by status | DRAFT/RECORDED/PAID/CANCELLED |
| TC-INV-009 | Invoice aging report | Số ngày từ invoiceDate đến nay |
| TC-INV-010 | Invoice total matches GRN | Validation logic |

**Invoice VAT Calculation**:

```
Subtotal: 10,000,000 VND
VAT (10%): 1,000,000 VND
─────────────────────────
Total:    11,000,000 VND
```

[INSERT SCREENSHOT HERE: Supplier invoice form]

#### 8.2.4. PaymentFlowTest.java (10 test cases)

| Test ID | Mô tả | Kết quả mong đợi |
|---------|-------|------------------|
| TC-PAY-001 | Record cash payment | Payment method=CASH |
| TC-PAY-002 | Record bank transfer payment | method=TRANSFER, có referenceNumber |
| TC-PAY-003 | Record card payment | method=CARD |
| TC-PAY-004 | Query payments by method | Filter CASH/TRANSFER/CARD |
| TC-PAY-005 | Query payments by collection status | COLLECTED_BY_SHIPPER/SUBMITTED/RECONCILED |
| TC-PAY-006 | Payment linked to customer order | customerOrderId không null |
| TC-PAY-007 | Payment idempotency by key | Cùng key → cùng payment |
| TC-PAY-008 | Payment verification flow | COLLECTED → verified → SUBMITTED |
| TC-PAY-009 | Payment reconciliation report | Report theo date range |
| TC-PAY-010 | Payment audit trail | AuditLog có entityType=PAYMENT |

**Payment Method Distribution**:

| Method | Use Case | Reference Number |
|--------|----------|------------------|
| CASH | COD, tiền mặt tại cửa hàng | Không |
| TRANSFER | Chuyển khoản ngân hàng | Transaction ID |
| CARD | Thanh toán qua thẻ | Card transaction number |

[INSERT SCREENSHOT HERE: Payment method selection]

### 8.3. API Endpoints cho Module 4

| Method | Endpoint | Permission Required |
|--------|----------|---------------------|
| POST | /api/v1/cylinders/transactions | CYLINDER_MOVEMENT_RECORD |
| GET | /api/v1/cylinders/debts | CYLINDER_MOVEMENT_VIEW |
| POST | /api/v1/cylinders/reconcile | CYLINDER_RECONCILE |
| POST | /api/v1/cash-settlements | COD_VIEW |
| POST | /api/v1/cash-settlements/{id}/reconcile | COD_RECONCILE |
| POST | /api/v1/cash-settlements/{id}/confirm | COD_SETTLEMENT_CONFIRM |
| POST | /api/v1/supplier-invoices | SUPPLIER_INVOICE_CREATE (tên tạm) |
| POST | /api/v1/supplier-invoices/{id}/record | SUPPLIER_INVOICE_RECORD |
| POST | /api/v1/payments | PAYMENT_RECORD |
| GET | /api/v1/payments | PAYMENT_VIEW (tên tạm) |

### 8.4. Checklist nghiệm thu Module 4 (Hảo)

- [ ] 40 test cases đều passed
- [ ] Code coverage >= 70% cho cylinder & payment packages
- [ ] Screenshot cylinder tracking và settlement flow
- [ ] Document bugs phát hiện
- [ ] Code review bởi Nghĩa
- [ ] Merge vào branch `test/module4`

[INSERT SCREENSHOT HERE: TestNG HTML report cho Module 4]

---

## 9. INTEGRATION TESTS - TOÀN BỘ NHÓM

### 9.1. Tổng quan Integration Tests

**Mục tiêu**: Kiểm thử end-to-end flows liên quan nhiều modules

**Phạm vi**:
- End-to-end order flow (order → delivery → payment → cylinder)
- Purchase order → GRN → Stock update
- Approval workflow (Phase 6B)

### 9.2. Danh sách Test Classes

#### 9.2.1. EndToEndOrderFlowTest.java (10 test cases)

| Test ID | Mô tả | Người phụ trách |
|---------|-------|-----------------|
| INT-E2E-001 | Create customer and order | Phúc |
| INT-E2E-002 | Confirm and assign order | Phúc |
| INT-E2E-003 | Update order to delivering | Phúc |
| INT-E2E-004 | Check stock before completion | Nhật Anh |
| INT-E2E-005 | Complete order with payment and cylinder | Phúc + Hảo |
| INT-E2E-006 | Verify stock decreased | Nhật Anh |
| INT-E2E-007 | Verify inventory transaction created | Nhật Anh |
| INT-E2E-008 | Verify payment recorded | Hảo |
| INT-E2E-009 | Verify cylinder debt updated | Hảo |
| INT-E2E-010 | Verify audit trail complete | Nghĩa |

**E2E Flow Diagram**:

```
┌─────────────┐
│ 1. Create   │
│    Order    │
└──────┬──────┘
       │
       ↓
┌─────────────┐
│ 2. Confirm  │
│    & Assign │
└──────┬──────┘
       │
       ↓
┌─────────────┐
│ 3. Deliver  │
│    Status   │
└──────┬──────┘
       │
       ↓
┌──────────────────────────────┐
│ 4. Complete Order            │
│    - Decrease stock          │
│    - Record payment          │
│    - Update cylinder debt    │
│    - Create delivery report  │
└──────┬───────────────────────┘
       │
       ↓
┌─────────────┐
│ 5. Verify   │
│    All Data │
└─────────────┘
```

[INSERT SCREENSHOT HERE: E2E test execution log]

#### 9.2.2. PurchaseOrderToGoodsReceiptTest.java (10 test cases)

| Test ID | Mô tả | Người phụ trách |
|---------|-------|-----------------|
| INT-PO-001 | Check initial stock | Nhật Anh |
| INT-PO-002 | Create purchase order | Nhật Anh |
| INT-PO-003 | Submit and approve PO | Nhật Anh |
| INT-PO-004 | Create GRN from PO | Nhật Anh |
| INT-PO-005 | Count received goods | Nhật Anh |
| INT-PO-006 | Inspect goods quality | Nhật Anh |
| INT-PO-007 | Confirm GRN | Nhật Anh |
| INT-PO-008 | Verify stock increased by good quantity only | Nhật Anh |
| INT-PO-009 | Verify inventory transaction created | Nhật Anh |
| INT-PO-010 | Verify cannot confirm GRN twice | Nhật Anh |

**PO → GRN Flow**:

```
Ordered: 50 units
  ↓
Received: 48 units (2 short)
  ↓
Inspected:
  - Good: 46 units
  - Damaged: 2 units
  ↓
Confirmed → Stock increases by 46 units only
```

[INSERT SCREENSHOT HERE: PO to GRN complete flow]

#### 9.2.3. ApprovalWorkflowTest.java (10 test cases)

| Test ID | Mô tả | Người phụ trách |
|---------|-------|-----------------|
| INT-APPR-001 | Set approval policy | Nghĩa |
| INT-APPR-002 | Operation below threshold auto-approved | Nghĩa |
| INT-APPR-003 | Operation above threshold creates request | Nghĩa |
| INT-APPR-004 | Approval request submitted | Nghĩa |
| INT-APPR-005 | Approve request | Nghĩa |
| INT-APPR-006 | Reject request | Nghĩa |
| INT-APPR-007 | Multi-level approval | Nghĩa |
| INT-APPR-008 | Query approval history | Nghĩa |
| INT-APPR-009 | Approval notification | Nghĩa |
| INT-APPR-010 | Approval audit trail | Nghĩa |

**Approval Workflow**:

```
┌────────────────────────┐
│ Large Inventory Adjust │
│ (> threshold)          │
└───────────┬────────────┘
            │
            ↓
┌────────────────────────┐
│ ApprovalRequest PENDING│
└───────────┬────────────┘
            │
      ┌─────┴─────┐
      ↓           ↓
 [Approve]    [Reject]
      │           │
      ↓           ↓
 Execute      Return to
 Adjustment   Requester
```

[INSERT SCREENSHOT HERE: Approval request list]

### 9.3. Checklist nghiệm thu Integration Tests

- [ ] 30 integration test cases đều passed
- [ ] Screenshot all integration flows
- [ ] Document cross-module bugs
- [ ] All team members reviewed
- [ ] Merge vào branch `test/integration`

---

## 10. HƯỚNG DẪN CHẠY TEST

### 10.1. Chuẩn bị môi trường

#### Bước 1: Cài đặt dependencies

```bash
cd d:\jv5\DuAnTN
mvn clean install
```

#### Bước 2: Khởi động database

```bash
# SQL Server (production)
# Hoặc H2 (test) - tự động khởi động với Spring Boot
```

#### Bước 3: Khởi động ứng dụng

```bash
mvn spring-boot:run
# Ứng dụng chạy tại http://localhost:8080
```

[INSERT SCREENSHOT HERE: Application startup log]

### 10.2. Chạy test từ Maven

#### Chạy toàn bộ test suite:

```bash
mvn test
```

#### Chạy một module cụ thể:

```bash
# Module 1 - Authentication
mvn test -Dtest="poly.duantn.testng.module1.*"

# Module 2 - Inventory
mvn test -Dtest="poly.duantn.testng.module2.*"

# Module 3 - Orders
mvn test -Dtest="poly.duantn.testng.module3.*"

# Module 4 - Cylinders
mvn test -Dtest="poly.duantn.testng.module4.*"

# Integration tests
mvn test -Dtest="poly.duantn.testng.integration.*"
```

#### Chạy một test class cụ thể:

```bash
mvn test -Dtest="AuthenticationFlowTest"
```

[INSERT SCREENSHOT HERE: Maven test execution]

### 10.3. Chạy test từ IDE

#### Eclipse:

1. Right-click `testng-suite.xml`
2. Run As → TestNG Suite

#### IntelliJ IDEA:

1. Right-click `testng-suite.xml`
2. Run 'testng-suite.xml'

[INSERT SCREENSHOT HERE: TestNG run configuration trong IDE]

### 10.4. Xem test report

Sau khi chạy test, report được tạo tại:

```
target/surefire-reports/
├── index.html              ← TestNG HTML report
├── emailable-report.html   ← Email-friendly report
└── testng-results.xml      ← XML results
```

**Mở report**:

```bash
# Windows
start target/surefire-reports/index.html

# Mac/Linux
open target/surefire-reports/index.html
```

[INSERT SCREENSHOT HERE: TestNG HTML report homepage]

### 10.5. Test data management

#### Seed data trong DataInitializer:

- 9 vai trò mặc định (OWNER, ADMIN, WAREHOUSE, SALES, DISPATCHER, SHIPPER, ACCOUNTANT, EMPLOYEE, CUSTOMER)
- 120+ permission codes
- Test users:
  - `admin/admin123` (OWNER)
  - `accountant/accountant123` (ACCOUNTANT)
  - `shipper01/shipper123` (SHIPPER)
  - `employee01/employee123` (EMPLOYEE)
  - `customer01/customer123` (CUSTOMER)
- Sample customers, suppliers, inventory items

#### Clean up test data:

Nếu cần reset database:

```bash
# Xóa database và chạy lại migration
mvn flyway:clean flyway:migrate
# Hoặc set app.data.reset-on-startup=true trong application.properties
```

[INSERT SCREENSHOT HERE: DataInitializer seed log]

---

## 11. CHECKLIST VÀ NGHIỆM THU

### 11.1. Checklist tổng thể

#### Code Quality:

- [ ] Tất cả test classes extend `BaseTestNG`
- [ ] Test naming convention: `TC-{MODULE}-{NUMBER}`
- [ ] Mỗi test có `@Test` annotation với `priority` và `description`
- [ ] Có assertions với messages rõ ràng
- [ ] Có error handling (try-catch nếu cần)
- [ ] Code không có warnings

#### Test Coverage:

- [ ] Module 1: 40 test cases (Nghĩa)
- [ ] Module 2: 40 test cases (Nhật Anh)
- [ ] Module 3: 40 test cases (Phúc)
- [ ] Module 4: 40 test cases (Hảo)
- [ ] Integration: 30 test cases (Toàn nhóm)
- [ ] **Tổng: 190 test cases**

#### Documentation:

- [ ] Tài liệu này (HDSD_TEST_POLYGAS.docx) hoàn chỉnh
- [ ] Screenshots đầy đủ cho mỗi section
- [ ] Bug report (nếu có) được document
- [ ] Test report HTML được export

#### Git & CI/CD:

- [ ] Mỗi module có branch riêng
- [ ] Code được review trước khi merge
- [ ] Không có conflict khi merge
- [ ] Maven build thành công
- [ ] CI/CD pipeline chạy test tự động

[INSERT SCREENSHOT HERE: Git branch structure]

### 11.2. Test report summary

#### Expected Results:

| Metric | Target | Actual | Status |
|--------|--------|--------|--------|
| Total test cases | 190 | ___ | ⬜ |
| Passed | 190 (100%) | ___ | ⬜ |
| Failed | 0 | ___ | ⬜ |
| Skipped | 0 | ___ | ⬜ |
| Execution time | < 30 minutes | ___ | ⬜ |
| Code coverage | >= 70% | ___ | ⬜ |

[INSERT SCREENSHOT HERE: Final test execution summary]

### 11.3. Known issues & limitations

#### Limitations:

1. **Frontend testing**: Tài liệu này chỉ cover backend API testing. Frontend Vue 3 cần test riêng bằng Jest/Vitest.
2. **Performance testing**: TestNG tests không cover load testing. Cần JMeter/Gatling riêng.
3. **Security testing**: Penetration testing cần tools chuyên dụng (OWASP ZAP, Burp Suite).
4. **Browser testing**: API tests không cover browser compatibility.

#### Known issues (nếu có):

| Issue ID | Mô tả | Module | Severity | Assigned To |
|----------|-------|--------|----------|-------------|
| ___ | ___ | ___ | ___ | ___ |

### 11.4. Sign-off

| Vai trò | Họ tên | Chữ ký | Ngày |
|---------|--------|--------|------|
| Test Lead | ___________ | _______ | ______ |
| Module 1 (Nghĩa) | ___________ | _______ | ______ |
| Module 2 (Nhật Anh) | ___________ | _______ | ______ |
| Module 3 (Phúc) | ___________ | _______ | ______ |
| Module 4 (Hảo) | ___________ | _______ | ______ |
| Project Manager | ___________ | _______ | ______ |

---

## PHỤ LỤC

### A. TestNG Annotations Reference

| Annotation | Mô tả | Ví dụ |
|------------|-------|-------|
| `@Test` | Đánh dấu test method | `@Test(priority=1)` |
| `@BeforeClass` | Chạy trước tất cả tests trong class | Setup data |
| `@AfterClass` | Chạy sau tất cả tests trong class | Cleanup |
| `@DataProvider` | Cung cấp data cho parameterized tests | Nhiều credentials |
| `@BeforeMethod` | Chạy trước mỗi test method | Reset state |
| `@AfterMethod` | Chạy sau mỗi test method | Cleanup |

### B. REST Assured Cheat Sheet

```java
// GET request
Response response = authenticatedRequest()
    .queryParam("status", "PENDING")
    .get("/api/v1/customer-orders");

// POST request
Response response = authenticatedRequest()
    .body(requestData)
    .post("/api/v1/customer-orders");

// PUT request
Response response = authenticatedRequest()
    .body(updateData)
    .put("/api/v1/customer-orders/{id}");

// DELETE request
Response response = authenticatedRequest()
    .delete("/api/v1/customer-orders/{id}");

// Assertions
assertEquals(response.getStatusCode(), 200);
assertNotNull(response.jsonPath().getString("data.id"));
assertTrue(response.getBody().asString().contains("SUCCESS"));
```

### C. Common Test Patterns

#### Pattern 1: Create-Verify

```java
@Test(priority = 1)
public void testCreateResource() {
    Response response = authenticatedRequest()
        .body(createData)
        .post("/api/v1/resources");
    
    assertSuccess(response);
    resourceId = extractUuidFromResponse(response, "data.id");
}

@Test(priority = 2, dependsOnMethods = "testCreateResource")
public void testVerifyResource() {
    Response response = authenticatedRequest()
        .get("/api/v1/resources/" + resourceId);
    
    assertSuccess(response);
    assertEquals(response.jsonPath().getString("data.name"), "Expected Name");
}
```

#### Pattern 2: Data Provider

```java
@DataProvider(name = "userRoles")
public Object[][] provideUserRoles() {
    return new Object[][] {
        {"ADMIN", "admin123"},
        {"EMPLOYEE", "employee123"},
        {"CUSTOMER", "customer123"}
    };
}

@Test(dataProvider = "userRoles")
public void testLoginWithDifferentRoles(String username, String password) {
    loginAs(username, password);
    // Test logic...
}
```

#### Pattern 3: Negative Testing

```java
@Test
public void testInvalidInput() {
    Map<String, Object> invalidData = Map.of("quantity", -100);
    
    Response response = authenticatedRequest()
        .body(invalidData)
        .post("/api/v1/inventory/adjust");
    
    assertError(response, 400);
    assertErrorMessage(response, "Quantity must be positive");
}
```

### D. Troubleshooting

#### Issue: Tests fail với "Connection refused"

**Solution**: Đảm bảo ứng dụng đang chạy trên port 8080

```bash
mvn spring-boot:run
# Đợi ứng dụng khởi động xong rồi mới chạy tests
```

#### Issue: Tests fail với "401 Unauthorized"

**Solution**: Kiểm tra JWT token có hợp lệ không

```java
// Debug token
System.out.println("Token: " + this.authToken);

// Re-login
loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
```

#### Issue: Tests chạy chậm

**Solution**: Enable parallel execution

```xml
<!-- testng-suite.xml -->
<suite name="PolyGas Test Suite" parallel="classes" thread-count="4">
```

#### Issue: Database conflicts

**Solution**: Sử dụng `@Transactional` hoặc cleanup data

```java
@AfterClass
public void cleanup() {
    // Delete test data
    if (testOrderId != null) {
        authenticatedRequest().delete("/api/v1/customer-orders/" + testOrderId);
    }
}
```

---

## KẾT LUẬN

Tài liệu này cung cấp hướng dẫn đầy đủ để 4 thành viên nhóm (Nghĩa, Nhật Anh, Phúc, Hảo) thực hiện kiểm thử hệ thống PolyGas với 190 test cases covering:

- ✅ Authentication & Authorization (40 tests)
- ✅ Inventory & GRN (40 tests)
- ✅ Order & Delivery (40 tests)
- ✅ Cylinder & Payment (40 tests)
- ✅ Integration flows (30 tests)

**Tổng thời gian ước tính**: 14 ngày làm việc

**Deliverables**:
1. 18 test classes hoàn chỉnh
2. TestNG HTML report
3. Bug report (nếu có)
4. Code coverage report
5. Tài liệu này với screenshots đầy đủ

**Next Steps**:
1. Review tài liệu này với toàn nhóm
2. Setup môi trường test
3. Phân công cụ thể cho mỗi người
4. Bắt đầu viết tests theo module
5. Daily standup để sync tiến độ
6. Final review và sign-off

---

**Document Version**: 1.0  
**Last Updated**: 13/12/2024  
**Author**: Kiro AI Assistant  
**Reviewed By**: PolyGas Team  

---

**CẢM ƠN VÀ CHÚC NHÓM KIỂM THỬ THÀNH CÔNG!** 🚀
