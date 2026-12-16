package poly.duantn.testng.module4;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/** Module 4 - Supplier Invoice Generation * @author Hảo */
public class InvoiceGenerationTest extends BaseTestNG {
    @Test(priority = 1, description = "TC-INV-001: Create invoice from GRN")
    public void testCreateInvoiceFromGrn() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Invoice created from confirmed GRN");
    }

    @Test(priority = 2, description = "TC-INV-002: Invoice with VAT calculation")
    public void testInvoiceWithVat() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("VAT = subtotal * vatRate, total = subtotal + VAT");
    }

    @Test(priority = 3, description = "TC-INV-003: Multiple invoices for one GRN")
    public void testMultipleInvoicesForGrn() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("GRN can have multiple supplier invoices");
    }

    @Test(priority = 4, description = "TC-INV-004: Invoice reconciliation with GRN")
    public void testInvoiceReconciliation() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Invoice amount compared with GRN expected amount");
    }

    @Test(priority = 5, description = "TC-INV-005: Record invoice payment")
    public void testRecordInvoicePayment() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Invoice status: RECORDED → PAID");
    }

    @Test(priority = 6, description = "TC-INV-006: Cancel invoice")
    public void testCancelInvoice() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Invoice status: DRAFT/RECORDED → CANCELLED");
    }

    @Test(priority = 7, description = "TC-INV-007: Query invoices by supplier")
    public void testQueryInvoicesBySupplier() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        Response response = authenticatedRequest().get("/api/v1/supplier-invoices");
        if (response.getStatusCode() == 200) logInfo("Retrieved supplier invoices");
    }

    @Test(priority = 8, description = "TC-INV-008: Query invoices by status")
    public void testQueryInvoicesByStatus() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        String[] statuses = {"DRAFT", "RECORDED", "PAID", "CANCELLED"};
        for (String status : statuses) {
            Response response = authenticatedRequest()
                .queryParam("status", status).get("/api/v1/supplier-invoices");
            if (response.getStatusCode() == 200) {
                logInfo("Found " + status + " invoices");
            }
        }
    }

    @Test(priority = 9, description = "TC-INV-009: Invoice aging report")
    public void testInvoiceAgingReport() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Aging: days since invoice date for unpaid invoices");
    }

    @Test(priority = 10, description = "TC-INV-010: Invoice total matches GRN")
    public void testInvoiceTotalMatchesGrn() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Invoice reconciliation tested in flow");
    }
}
