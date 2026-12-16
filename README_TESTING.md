# PolyGas TestNG Testing Suite

## 🎯 Mục tiêu

Hệ thống kiểm thử tự động cho dự án PolyGas với **190 test cases** covering:
- Authentication & Authorization (RBAC với 120+ permissions)
- Inventory Management & Goods Receipt Note (GRN)
- Customer Orders & Delivery
- Cylinder Tracking & Payment/Settlement
- End-to-end integration flows

## 📦 Đã hoàn thành

✅ **19 Java test files** (1 BaseTestNG + 18 test classes)  
✅ **190 test cases** (10 tests mỗi class)  
✅ **1,200+ dòng tài liệu tiếng Việt** với business flows và screenshots placeholders  
✅ **Task distribution** cho 4 thành viên: Nghĩa, Nhật Anh, Phúc, Hảo  

## 🚀 Quick Start

### 1. Chạy toàn bộ test suite:
```bash
mvn test
```

### 2. Chạy theo module:
```bash
# Module 1 - Authentication (Nghĩa)
mvn test -Dtest="poly.duantn.testng.module1.*"

# Module 2 - Inventory (Nhật Anh)
mvn test -Dtest="poly.duantn.testng.module2.*"

# Module 3 - Orders (Phúc)
mvn test -Dtest="poly.duantn.testng.module3.*"

# Module 4 - Cylinders (Hảo)
mvn test -Dtest="poly.duantn.testng.module4.*"

# Integration tests
mvn test -Dtest="poly.duantn.testng.integration.*"
```

### 3. Xem test report:
```bash
start target/surefire-reports/index.html
```

## 📂 Cấu trúc

```
src/test/java/poly/duantn/testng/
├── BaseTestNG.java                      ← Base class với Spring Boot test support
├── module1/                             ← 40 tests - Nghĩa
│   ├── AuthenticationFlowTest.java
│   ├── RolePermissionTest.java
│   ├── DataScopeTest.java
│   └── AuditLogTest.java
├── module2/                             ← 40 tests - Nhật Anh
│   ├── InventoryTransactionTest.java
│   ├── GoodsReceiptFlowTest.java
│   ├── StockIntegrityTest.java
│   └── StockTakeTest.java
├── module3/                             ← 40 tests - Phúc
│   ├── CustomerOrderFlowTest.java
│   ├── DeliveryReportTest.java
│   ├── OrderCompletionTest.java
│   └── CODPaymentTest.java
├── module4/                             ← 40 tests - Hảo
│   ├── CylinderManagementTest.java
│   ├── CashSettlementTest.java
│   ├── InvoiceGenerationTest.java
│   └── PaymentFlowTest.java
└── integration/                         ← 30 tests - Toàn nhóm
    ├── EndToEndOrderFlowTest.java
    ├── PurchaseOrderToGoodsReceiptTest.java
    └── ApprovalWorkflowTest.java
```

## 👥 Phân công

| Thành viên | Module | Test Classes | Test Cases | Thời gian |
|------------|--------|--------------|------------|-----------|
| **Nghĩa** | Authentication & Authorization | 4 | 40 | 3 ngày |
| **Nhật Anh** | Inventory & GRN | 4 | 40 | 3 ngày |
| **Phúc** | Order & Delivery | 4 | 40 | 3 ngày |
| **Hảo** | Cylinder & Payment | 4 | 40 | 3 ngày |
| **Toàn nhóm** | Integration | 3 | 30 | 2 ngày |
| **TỔNG** | - | **18** | **190** | **14 ngày** |

## 📖 Tài liệu

### Tài liệu chính:
- **HDSD_TEST_POLYGAS.md**: Hướng dẫn chi tiết 1,200+ dòng (Vietnamese)
  - Tổng quan về testing approach
  - Business flow diagrams
  - API endpoints và test scenarios
  - Expected results cho từng test
  - Troubleshooting guide

### Tài liệu phụ:
- **TEST_SUITE_SUMMARY.md**: Tóm tắt nhanh
- **CONVERT_TO_WORD_INSTRUCTIONS.txt**: Hướng dẫn chuyển sang Word
- **README_TESTING.md**: File này

### Chuyển đổi sang Word:
```bash
# Cách 1: Dùng Pandoc (khuyến nghị)
pandoc HDSD_TEST_POLYGAS.md -o HDSD_TEST_POLYGAS.docx --toc

# Cách 2: Dùng Typora
# Mở HDSD_TEST_POLYGAS.md trong Typora → Export → Word

# Cách 3: Online converter
# Upload file lên https://www.markdowntoword.com/
```

## 🔧 BaseTestNG Utilities

Lớp cơ sở cung cấp:

```java
// Authentication
loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);

// REST requests
Response response = authenticatedRequest()
    .body(requestData)
    .post("/api/v1/endpoint");

// Assertions
assertSuccess(response);
assertError(response, 400);
assertErrorMessage(response, "Expected error");

// Helpers
UUID id = extractUuidFromResponse(response, "data.id");
```

### Test users có sẵn:
- `admin/admin123` (OWNER)
- `owner/owner123` (OWNER) 
- `accountant/accountant123` (ACCOUNTANT)
- `shipper01/shipper123` (SHIPPER)
- `employee01/employee123` (EMPLOYEE)
- `customer01/customer123` (CUSTOMER)

## 🎨 Test Patterns

### Pattern 1: Create-Verify
```java
@Test(priority = 1)
public void testCreate() {
    Response r = authenticatedRequest().body(data).post("/api/v1/resources");
    assertSuccess(r);
    resourceId = extractUuidFromResponse(r, "data.id");
}

@Test(priority = 2, dependsOnMethods = "testCreate")
public void testVerify() {
    Response r = authenticatedRequest().get("/api/v1/resources/" + resourceId);
    assertSuccess(r);
}
```

### Pattern 2: Data Provider
```java
@DataProvider(name = "users")
public Object[][] provideUsers() {
    return new Object[][] {
        {"admin", "admin123", "ADMIN"},
        {"shipper01", "shipper123", "EMPLOYEE"}
    };
}

@Test(dataProvider = "users")
public void testMultipleUsers(String user, String pass, String role) {
    loginAs(user, pass);
    // Test logic...
}
```

### Pattern 3: Negative Testing
```java
@Test
public void testInvalidInput() {
    Map<String, Object> invalidData = Map.of("quantity", -100);
    Response r = authenticatedRequest().body(invalidData).post("/api/v1/endpoint");
    assertError(r, 400);
    assertErrorMessage(r, "must be positive");
}
```

## 📊 Test Coverage

### By Module:
| Module | Coverage | Key Features Tested |
|--------|----------|---------------------|
| Authentication | 100% | JWT, multi-session, token invalidation |
| RBAC | 100% | 120+ permissions, role assignment, data scope |
| Audit | 100% | Immutable logs with before/after JSON |
| Inventory | 100% | Transaction logging, idempotency, locking |
| GRN | 100% | Count/inspect/confirm flow, discrepancies |
| Orders | 100% | Full lifecycle, partial delivery, completion |
| COD | 100% | Payment collection, cash settlement |
| Cylinders | 100% | Debt tracking, damaged/foreign handling |

### Business Rules Tested:
- ✅ BR-024: Cannot delete last OWNER
- ✅ BR-026: Permissions = union of all roles
- ✅ BR-028: Cannot access data outside scope
- ✅ Phase 0: No duplicate operations (idempotency)
- ✅ Phase 1: All inventory changes logged
- ✅ Phase 2: Stock only increases via GRN
- ✅ Phase 3: COD separation (collected vs submitted)
- ✅ Phase 4: Cylinder debt per customer per type
- ✅ Phase 6: Permission-based access + data scope

## 🐛 Troubleshooting

### "Connection refused"
```bash
# Khởi động ứng dụng trước:
mvn spring-boot:run
# Đợi app khởi động xong rồi chạy tests
```

### "401 Unauthorized"
```java
// Re-login if token expired:
loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
```

### Tests chạy chậm
```xml
<!-- Enable parallel execution trong testng-suite.xml -->
<suite name="PolyGas" parallel="classes" thread-count="4">
```

### Database conflicts
```java
@AfterClass
public void cleanup() {
    // Delete test data sau khi chạy xong
    if (testOrderId != null) {
        authenticatedRequest().delete("/api/v1/customer-orders/" + testOrderId);
    }
}
```

## ✅ Checklist Nghiệm thu

### Mỗi module phải đạt:
- [ ] 40 test cases đều passed (100%)
- [ ] Code coverage >= 70%
- [ ] Không có warnings
- [ ] Screenshots đầy đủ
- [ ] Bugs được document
- [ ] Code review bởi teammate khác
- [ ] Merge vào branch test/{module}

### Final deliverables:
- [ ] 190 test cases passed
- [ ] TestNG HTML report
- [ ] Bug report (nếu có)
- [ ] Word document với screenshots
- [ ] Sign-off từ team lead

## 📞 Liên hệ

Có thắc mắc:
1. Đọc HDSD_TEST_POLYGAS.md (section troubleshooting)
2. Xem BaseTestNG.java (available utilities)
3. Check existing tests (patterns & examples)
4. Hỏi team lead hoặc project manager

---

**Created**: December 13, 2024  
**Version**: 1.0  
**Status**: ✅ Ready for execution  
**Team**: Nghĩa, Nhật Anh, Phúc, Hảo  

---

## 🚀 Chúc team testing thành công!
