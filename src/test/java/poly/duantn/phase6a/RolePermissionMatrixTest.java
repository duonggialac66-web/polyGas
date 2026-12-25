package poly.duantn.phase6a;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.config.DataInitializer;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;

import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 6A - P6A-7: Ma trận quyền mặc định theo Phụ lục B và ràng buộc
 * annotation trên toàn bộ controller.
 */
class RolePermissionMatrixTest {

    /** Gọi trực tiếp ma trận quyền mặc định của DataInitializer qua reflection. */
    @SuppressWarnings("unchecked")
    private Set<PermissionCode> defaults(String roleCode) {
        DataInitializer initializer = Mockito.mock(DataInitializer.class, Mockito.CALLS_REAL_METHODS);
        Set<PermissionCode> result = ReflectionTestUtils.invokeMethod(
                initializer, "defaultPermissionsFor", roleCode);
        assertNotNull(result, "Ma trận quyền của " + roleCode + " không được null");
        return result;
    }

    @Test
    @DisplayName("TC-P6A-7-14: OWNER và ADMIN nhận toàn bộ catalog")
    void ownerAndAdminHaveFullCatalog() {
        Set<PermissionCode> all = EnumSet.allOf(PermissionCode.class);
        assertEquals(all, defaults("OWNER"));
        assertEquals(all, defaults("ADMIN"));
    }

    @Test
    @DisplayName("TC-P6A-7-15: ACCOUNTANT giữ quyền tài chính/lương/COD, không tạo đơn bán hay giao hàng")
    void accountantMatrix() {
        Set<PermissionCode> permissions = defaults("ACCOUNTANT");
        assertTrue(permissions.contains(PermissionCode.DASHBOARD_VIEW));
        assertTrue(permissions.contains(PermissionCode.FINANCIAL_DASHBOARD_VIEW));
        assertTrue(permissions.contains(PermissionCode.INVENTORY_HISTORY_VIEW));
        assertTrue(permissions.contains(PermissionCode.AUDIT_LOG_VIEW));
        assertTrue(permissions.contains(PermissionCode.PAYMENT_RECORD));
        assertTrue(permissions.contains(PermissionCode.COD_SETTLEMENT_CONFIRM));
        assertTrue(permissions.contains(PermissionCode.EXPENSE_MANAGE));
        assertTrue(permissions.contains(PermissionCode.COST_VIEW));
        assertTrue(permissions.contains(PermissionCode.PROFIT_VIEW));
        assertTrue(permissions.contains(PermissionCode.SALARY_VIEW));
        assertTrue(permissions.contains(PermissionCode.SALARY_MANAGE));
        assertFalse(permissions.contains(PermissionCode.SALES_ORDER_CREATE));
        assertFalse(permissions.contains(PermissionCode.DELIVERY_ASSIGN));
        assertFalse(permissions.contains(PermissionCode.GOODS_RECEIPT_CONFIRM));
        assertFalse(permissions.contains(PermissionCode.CHAT_SUPPORT));
        assertFalse(permissions.contains(PermissionCode.USER_DISABLE));
    }

    @Test
    @DisplayName("TC-P6A-7-16: CSKH gộp bán hàng & điều phối, không xem lương/chi phí/đối soát COD")
    void cskhMatrix() {
        Set<PermissionCode> permissions = defaults("CSKH");
        assertTrue(permissions.contains(PermissionCode.CUSTOMER_CREATE));
        assertTrue(permissions.contains(PermissionCode.SALES_ORDER_VIEW));
        assertTrue(permissions.contains(PermissionCode.SALES_ORDER_CREATE));
        assertTrue(permissions.contains(PermissionCode.SALES_ORDER_CONFIRM));
        assertTrue(permissions.contains(PermissionCode.DELIVERY_ASSIGN));
        assertTrue(permissions.contains(PermissionCode.EMPLOYEE_LOCATION_VIEW));
        assertTrue(permissions.contains(PermissionCode.CHAT_SUPPORT));
        assertFalse(permissions.contains(PermissionCode.SALARY_VIEW));
        assertFalse(permissions.contains(PermissionCode.EXPENSE_MANAGE));
        assertFalse(permissions.contains(PermissionCode.COD_RECONCILE));
        assertFalse(permissions.contains(PermissionCode.GOODS_RECEIPT_CREATE));
        assertFalse(permissions.contains(PermissionCode.AUDIT_LOG_VIEW));
        assertFalse(permissions.contains(PermissionCode.USER_DISABLE));
    }

    @Test
    @DisplayName("TC-P6A-7-19: SHIPPER chỉ thao tác đơn được giao, không có SALES_ORDER_* hay DELIVERY_ASSIGN")
    void shipperMatrix() {
        Set<PermissionCode> permissions = defaults("SHIPPER");
        assertTrue(permissions.contains(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW));
        assertTrue(permissions.contains(PermissionCode.DELIVERY_RESULT_UPDATE));
        assertTrue(permissions.contains(PermissionCode.PAYMENT_RECORD));
        assertTrue(permissions.contains(PermissionCode.COD_SHIFT_CLOSE));
        assertTrue(permissions.contains(PermissionCode.EMPLOYEE_LOCATION_UPDATE));
        assertTrue(permissions.contains(PermissionCode.EXPENSE_MANAGE));
        assertTrue(permissions.contains(PermissionCode.FILE_UPLOAD));
        assertFalse(permissions.contains(PermissionCode.SALES_ORDER_VIEW));
        assertFalse(permissions.contains(PermissionCode.SALES_ORDER_CREATE));
        assertFalse(permissions.contains(PermissionCode.SALES_ORDER_UPDATE));
        assertFalse(permissions.contains(PermissionCode.SALES_ORDER_CONFIRM));
        assertFalse(permissions.contains(PermissionCode.DELIVERY_ASSIGN));
        assertFalse(permissions.contains(PermissionCode.GOODS_RECEIPT_CONFIRM));
        assertFalse(permissions.contains(PermissionCode.AUDIT_LOG_VIEW));
        assertFalse(permissions.contains(PermissionCode.CHAT_SUPPORT));
        assertFalse(permissions.contains(PermissionCode.USER_DISABLE));
    }

    @Test
    @DisplayName("TC-P6A-7-20: Các vai trò dư thừa (WAREHOUSE, EMPLOYEE) và CUSTOMER không thuộc catalog nhân viên")
    void obsoleteRolesAndCustomerHaveNoCatalogPermissions() {
        assertTrue(defaults("WAREHOUSE").isEmpty());
        assertTrue(defaults("EMPLOYEE").isEmpty());
        assertTrue(defaults("CUSTOMER").isEmpty());
    }

    @Test
    @DisplayName("TC-P6A-7-21: Không còn @PreAuthorize trong controller; mọi @RequirePermission có mã quyền")
    void controllersUsePermissionAnnotationsOnly() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        var candidates = scanner.findCandidateComponents("poly.duantn.controller");
        assertFalse(candidates.isEmpty(), "Phải quét được ít nhất một controller");

        for (var candidate : candidates) {
            Class<?> controller = Class.forName(candidate.getBeanClassName());
            assertNull(controller.getAnnotation(PreAuthorize.class),
                    controller.getSimpleName() + " còn @PreAuthorize cấp class");

            for (Method method : controller.getDeclaredMethods()) {
                assertNull(method.getAnnotation(PreAuthorize.class),
                        controller.getSimpleName() + "#" + method.getName() + " còn @PreAuthorize");

                RequirePermission requirement = method.getAnnotation(RequirePermission.class);
                if (requirement != null) {
                    assertTrue(requirement.value().length > 0,
                            controller.getSimpleName() + "#" + method.getName()
                                    + " khai báo @RequirePermission rỗng");
                }
            }
        }
    }
}
