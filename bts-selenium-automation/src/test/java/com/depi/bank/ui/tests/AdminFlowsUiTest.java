package com.depi.bank.ui.tests;

import com.depi.bank.ui.base.BaseUiTest;
import com.depi.bank.ui.pages.AdminConsolePage;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Automated UI tests for Admin Management Console
 * Traceability: US-03, US-21, US-22, US-23, US-24, ADM-01..06, BR-20, BR-25, SEC-11, TC-ADM-02..05, TC-ACC-07
 */
public class AdminFlowsUiTest extends BaseUiTest {

    @Test(priority = 1, description = "Verify Admin Dashboard loads as default active view (US-21, ADM-01)")
    public void testAdminDashboardDefaultActive() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        Assert.assertTrue(admin.isDashboardActiveByDefault(), "Admin Dashboard should be visible on initial load");
    }

    @Test(priority = 2, description = "Verify Customer search rejects <2 characters and matches valid query (ADM-02, BR-25, TC-ADM-02)")
    public void testAdminCustomerSearchValidationAndFiltering() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);

        admin.searchCustomers("a");
        Assert.assertTrue(admin.isCustomerSearchErrorVisible());
        Assert.assertTrue(admin.getCustomerSearchErrorText().contains("INVALID_SEARCH_QUERY"));

        admin.searchCustomers("Tarek");
        Assert.assertEquals(admin.getVisibleCustomerCount(), 1);
    }

    @Test(priority = 3, description = "Verify Accounts table filters accurately by Status (ADM-03, TC-ADM-03)")
    public void testAdminAccountsStatusFilter() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);

        admin.filterAccountsByStatus("Frozen");
        Assert.assertEquals(admin.getVisibleAccountCount(), 1);

        admin.filterAccountsByStatus("Closed");
        Assert.assertEquals(admin.getVisibleAccountCount(), 1);

        admin.filterAccountsByStatus("Active");
        Assert.assertEquals(admin.getVisibleAccountCount(), 3);
    }

    @Test(priority = 4, description = "Verify Freeze modal rejects empty reason and freezes account with valid reason (US-22, TC-ACC-07)")
    public void testAdminFreezeMandatoryReasonAndStatusChange() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        String targetAccount = "EG40 •••• 7701";

        admin.openFreezeModalForAccount(targetAccount);

        admin.submitFreezeOrUnfreezeReason("   ");
        Assert.assertTrue(admin.isReasonErrorVisible(), "Empty reason must display validation error");

        admin.submitFreezeOrUnfreezeReason("Suspicious activity reported");
        Assert.assertEquals(admin.getAccountStatusBadge(targetAccount), "Frozen");
    }

    @Test(priority = 5, description = "Verify Unfreeze modal rejects empty reason and restores FROZEN account to ACTIVE (US-22, TC-ACC-07)")
    public void testAdminUnfreezeMandatoryReasonAndStatusRestore() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        String frozenAccount = "EG55 •••• 9924";

        admin.openUnfreezeModalForAccount(frozenAccount);

        admin.submitFreezeOrUnfreezeReason("   ");
        Assert.assertTrue(admin.isReasonErrorVisible(), "Empty unfreeze reason must display validation error");

        admin.submitFreezeOrUnfreezeReason("Verified by customer");
        Assert.assertEquals(admin.getAccountStatusBadge(frozenAccount), "Active");
    }

    @Test(priority = 6, description = "Verify Audit Log filters by admin/action and Inspect modal displays cryptographic details without secrets (US-24, TC-ADM-04, SEC-11)")
    public void testAdminAuditLogFilterAndInspectModal() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);

        admin.filterAuditLog("Sherif Admin", "Account Status Override");
        Assert.assertEquals(admin.getVisibleAuditRowCount(), 1);

        admin.openFirstVisibleAuditInspectModal();
        String hash = admin.getAuditModalHash();
        String ip = admin.getAuditModalIp();
        String desc = admin.getAuditModalDescription();

        Assert.assertEquals(hash, "sig_88ef110b9912");
        Assert.assertEquals(ip, "192.168.4.10");
        Assert.assertTrue(desc.contains("Branch clearance #ZMK-442"));
        Assert.assertFalse(desc.toLowerCase().contains("password"), "Audit log must never expose passwords");
    }

    @Test(priority = 7, description = "Verify Admin manual Monthly Interest simulation completes (US-23, ADM-06)")
    public void testAdminManualInterestTrigger() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        admin.triggerMonthlyInterestSimulation();
        Assert.assertTrue(admin.getInterestRunResultText().contains("INT-2026-10-SIM"));
    }

    @Test(priority = 8, description = "Verify Top Customers (Richest Customer) Report renders ranking correctly (ADM-04, TC-ADM-03)")
    public void testTopCustomersRichestReport() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        admin.openTopCustomersReport();

        Assert.assertEquals(admin.getRichestCustomerName(), "Omar Farouk");
        Assert.assertEquals(admin.getRichestCustomerTotal(), "EGP 300,000.00");
        Assert.assertEquals(admin.getRankedCustomersRowCount(), 5);
    }

    @Test(priority = 9, description = "Verify Admin Logout confirmation modal terminates session and redirects to index.html (US-03)")
    public void testAdminLogoutRedirect() {
        AdminConsolePage admin = new AdminConsolePage(driver).open(baseUrl);
        admin.logoutAndWaitForLoginRedirect();
        Assert.assertTrue(driver.getCurrentUrl().contains("index.html"));
    }
}
