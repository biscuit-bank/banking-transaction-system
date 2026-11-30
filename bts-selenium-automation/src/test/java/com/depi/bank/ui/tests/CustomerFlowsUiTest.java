package com.depi.bank.ui.tests;

import com.depi.bank.ui.base.BaseUiTest;
import com.depi.bank.ui.pages.CustomerPortalPage;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Automated UI tests for Customer Portal Workflows
 * Traceability: US-03, US-05 to US-16, US-19, US-20, BR-01..27, TC-AUTH-02, TC-CUS-01, TC-ACC-01..05, TC-TX-01..05, TC-STMT-01..02
 */
public class CustomerFlowsUiTest extends BaseUiTest {

    @Test(priority = 1, description = "Verify Dashboard loads by default and Hide/Show Balance toggle works (US-10)")
    public void testDashboardDefaultViewAndBalanceToggle() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        Assert.assertTrue(portal.getGreeting().contains("Tarek"));
        Assert.assertEquals(portal.getTotalBalanceText(), "EGP 482,450.00");

        portal.clickToggleBalance();
        Assert.assertEquals(portal.getTotalBalanceText(), "••••••••••••");
        Assert.assertEquals(portal.getToggleBalanceLabel(), "Show Balance");

        portal.clickToggleBalance();
        Assert.assertEquals(portal.getTotalBalanceText(), "EGP 482,450.00");
    }

    @Test(priority = 2, description = "Verify Profile validation rejects invalid name/phone, keeps email read-only, and saves valid edits (US-05, TC-CUS-01)")
    public void testProfileValidationAndUpdate() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        Assert.assertTrue(portal.isProfileEmailReadOnly(), "Registered email must be read-only");

        portal.editProfile("M1", "12345");
        Assert.assertTrue(portal.getProfileNameError().contains("at least 3 characters"));
        Assert.assertTrue(portal.getProfilePhoneError().contains("10 to 15 digits"));

        portal.open(baseUrl);
        portal.editProfile("Tarek Mansour Ali", "+20 100 987 6543");
        Assert.assertTrue(portal.isProfileSuccessVisible());
        Assert.assertEquals(portal.getHeaderUserName(), "Tarek Mansour Ali");
    }

    @Test(priority = 3, description = "Verify Open Account product minimums, FD term visibility, and 5/5 quota enforcement (US-06..08, TC-ACC-02..03)")
    public void testOpenAccountRulesAndQuotaLimit() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        portal.openNewAccountModal();

        portal.selectNewAccountType("savings");
        Assert.assertFalse(portal.isFixedDepositTermVisible(), "FD term should be hidden for Savings");
        portal.selectNewAccountType("fixed");
        Assert.assertTrue(portal.isFixedDepositTermVisible(), "FD term must be visible for Fixed Deposit");

        portal.submitNewAccount("savings", "Travel Savings", "999.99", null);
        Assert.assertTrue(portal.getNewAccountError().contains("1,000.00"),
                "Expected Savings minimum error, got: " + portal.getNewAccountError());

        portal.submitNewAccount("savings", "Travel Savings", "1000.50", null);
        Assert.assertTrue(portal.getNewAccountSuccess().contains("Travel Savings"));
        Assert.assertTrue(portal.isAccountLimitReachedBannerVisible(), "5/5 limit banner must appear");
        Assert.assertTrue(portal.isSubmitNewAccountDisabled(), "Open Account button must disable at 5/5");
    }

    @Test(priority = 4, description = "Verify closing an ACTIVE zero-balance account disables closure button and frees 1 quota slot (US-09, TC-ACC-05)")
    public void testCloseZeroBalanceAccountReleasesQuota() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        Assert.assertEquals(portal.getAccountsQuotaCountText(), "4 / 5 Accounts");

        String closureResult = portal.openAndConfirmStudentAccountClosure();
        Assert.assertTrue(closureResult.contains("Student Checking Account"));
        Assert.assertTrue(closureResult.contains("1 account quota slot has been released"));

        Assert.assertTrue(portal.isStudentAccountCloseButtonDisabled(), "Close button must disable after closure");
        Assert.assertTrue(portal.getStudentAccountCloseButtonText().contains("Closed"));
        Assert.assertEquals(portal.getAccountsQuotaCountText(), "3 / 5 Accounts");
    }

    @Test(priority = 5, description = "Verify Quick Deposit & Withdrawal decimal validation and simulation (US-11..12, BR-01)")
    public void testDepositAndWithdrawalValidation() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);

        portal.openDepositModalFromDashboard();
        portal.submitDeposit("10.005");
        Assert.assertTrue(portal.getDepositValidationError().contains("2 decimal places"));

        portal.submitDeposit("500.25");
        Assert.assertTrue(portal.acceptSimulationAlert().contains("simulated successfully"));

        portal.openWithdrawalModalFromDashboard();
        portal.submitWithdrawal("250.50");
        Assert.assertTrue(portal.acceptSimulationAlert().contains("simulated successfully"));
    }

    @Test(priority = 6, description = "Verify Inter-Customer Transfer upfront 0.1% fee quote & confirmation (US-15, US-16, TC-TX-01)")
    public void testInterCustomerTransferFeeAndConfirmation() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);

        portal.fillAndSubmitTransfer(
                "checking",
                "200000001234",
                "Omar Khaled Hassan",
                "ipn",
                "1000.00",
                "Invoice 1042"
        );

        Assert.assertTrue(portal.isReviewModalVisible());
        Assert.assertEquals(portal.getReviewFeeText(), "EGP 1.00");
        Assert.assertEquals(portal.getReviewTotalDebitText(), "EGP 1,001.00");

        portal.confirmTransferInModal();
        Assert.assertTrue(portal.getSuccessReferenceId().startsWith("TXN-"));
        Assert.assertEquals(portal.getSuccessDebitedAmount(), "EGP 1,001.00");
    }

    @Test(priority = 7, description = "Verify Own-Account Transfer carries 0.00 EGP fee (US-14, BR-27, TC-TX-02)")
    public void testOwnAccountTransferZeroFee() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);

        portal.fillAndSubmitTransfer(
                "checking",
                "100000005519",
                "Tarek Mansour",
                "bts-internal",
                "500.00",
                "Savings top-up"
        );

        Assert.assertTrue(portal.isReviewModalVisible());
        Assert.assertEquals(portal.getReviewFeeText(), "EGP 0.00");
        Assert.assertEquals(portal.getReviewTotalDebitText(), "EGP 500.00");
        Assert.assertTrue(portal.getReviewFeeExplanation().contains("Free"));
    }

    @Test(priority = 8, description = "Verify Transfer rejects non-12-digit account and single txn > EGP 70,000 (BR-05, BR-23)")
    public void testTransferAccountLengthAndSingleLimitValidation() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);

        portal.fillAndSubmitTransfer("checking", "12345678901", "Omar Hassan", "ipn", "100.00", "Test");
        Assert.assertTrue(portal.getTransferValidationError().contains("12 digits"));

        portal.fillAndSubmitTransfer("savings", "200000001234", "Omar Hassan", "ipn", "70000.01", "Over limit");
        Assert.assertTrue(portal.getTransferValidationError().contains("70,000.00"));
    }

    @Test(priority = 9, description = "Verify Statements date range validation, FEE type filter, and Pagination (US-19, TC-STMT-01..02)")
    public void testStatementsFilteringAndPagination() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        portal.navigateTo("statements");

        Assert.assertEquals(portal.getStatementPageInfo(), "Ledger Page 1 of 3");
        Assert.assertEquals(portal.getVisibleStatementRowCount(), 5);

        portal.clickNextStatementPage();
        Assert.assertEquals(portal.getStatementPageInfo(), "Ledger Page 2 of 3");
        portal.clickPrevStatementPage();
        Assert.assertEquals(portal.getStatementPageInfo(), "Ledger Page 1 of 3");

        portal.filterStatements("2025-10-20", "2025-10-01", "all");
        Assert.assertTrue(portal.getStatementFilterError().contains("before the end date"));

        portal.resetStatementFilters();
        portal.filterStatements("", "", "fee");
        Assert.assertEquals(portal.getVisibleStatementRowCount(), 1);
    }

    @Test(priority = 10, description = "Verify Customer Logout confirmation modal redirects to index.html (US-03, TC-AUTH-02)")
    public void testCustomerLogoutRedirect() {
        CustomerPortalPage portal = new CustomerPortalPage(driver).open(baseUrl);
        portal.logoutAndWaitForLoginRedirect();
        Assert.assertTrue(driver.getCurrentUrl().contains("index.html"));
    }
}
