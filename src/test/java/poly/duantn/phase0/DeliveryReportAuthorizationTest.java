package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import poly.duantn.controller.DeliveryReportController;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Phase 0 - P0-7 + Phase 6A - P6A-6: Controller phiếu giao gas dùng permission
 * thay cho biểu thức role legacy.
 */
class DeliveryReportAuthorizationTest {

    @Test
    @DisplayName("TC-P0-7: Controller phiếu giao gas khai báo @RequirePermission đúng")
    void deliveryReportControllerUsesPermissionAnnotations() throws NoSuchMethodException {
        Method createReport = DeliveryReportController.class.getMethod(
                "createReport", DeliveryReportRequest.class,
                org.springframework.security.core.Authentication.class);
        Method getMyReports = DeliveryReportController.class.getMethod(
                "getMyReports", org.springframework.security.core.Authentication.class);
        Method getReportById = DeliveryReportController.class.getMethod(
                "getReportById", UUID.class);

        RequirePermission createAnno = createReport.getAnnotation(RequirePermission.class);
        RequirePermission myReportsAnno = getMyReports.getAnnotation(RequirePermission.class);
        RequirePermission detailAnno = getReportById.getAnnotation(RequirePermission.class);

        assertNotNull(createAnno, "createReport phải có @RequirePermission");
        assertNotNull(myReportsAnno, "getMyReports phải có @RequirePermission");
        assertNotNull(detailAnno, "getReportById phải có @RequirePermission");

        assertEquals(PermissionCode.DELIVERY_RESULT_UPDATE, createAnno.value()[0]);
        assertEquals(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW, myReportsAnno.value()[0]);
        assertEquals(PermissionCode.DELIVERY_REPORT_VIEW, detailAnno.value()[0]);
    }
}
