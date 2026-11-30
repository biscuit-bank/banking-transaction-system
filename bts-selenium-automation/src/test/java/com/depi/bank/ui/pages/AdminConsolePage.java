package com.depi.bank.ui.pages;

import com.depi.bank.ui.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page Object for admin.html (Core Banking Admin Portal).
 */
public class AdminConsolePage extends BasePage {

    private final By dashboardView = By.id("view-dashboard");

    // Customers Search
    private final By customerSearchInput = By.id("customer-search-input");
    private final By customerSearchBtn = By.id("btn-admin-customer-search");
    private final By customerSearchError = By.id("customer-search-error");
    private final By visibleCustomerRows = By.cssSelector("#customer-table-body tr.customer-row:not(.hidden)");

    // Accounts & Freeze/Unfreeze Modal
    private final By accFilterStatus = By.id("acc-filter-status");
    private final By accApplyFiltersBtn = By.cssSelector("#view-accounts button[onclick='filterAccountsTable()']");
    private final By visibleAccountRows = By.cssSelector("#accounts-table-body tr.account-row:not(.hidden)");
    private final By accountActionModal = By.id("account-action-modal");
    private final By accModalReason = By.id("acc-modal-reason");
    private final By accModalReasonError = By.id("acc-modal-reason-error");
    private final By accModalConfirmBtn = By.id("acc-modal-confirm-btn");

    // Audit Log & Details Modal
    private final By auditFilterUser = By.id("audit-filter-user");
    private final By auditFilterAction = By.id("audit-filter-action");
    private final By auditApplyFiltersBtn = By.cssSelector("#view-audit-log button[onclick='filterAuditTable()']");
    private final By visibleAuditRows = By.cssSelector("#audit-table-body tr.audit-row:not(.hidden)");
    private final By firstVisibleAuditInspectBtn = By.cssSelector("#audit-table-body tr.audit-row:not(.hidden) button[onclick^='openAuditModal']");
    private final By auditModal = By.id("audit-modal");
    private final By auditModalHash = By.id("audit-modal-hash");
    private final By auditModalIp = By.id("audit-modal-ip");
    private final By auditModalDesc = By.id("audit-modal-desc");

    // Interest Processing
    private final By runInterestTriggerBtn = By.cssSelector("#view-interest-processing button[onclick='openInterestModal()']");
    private final By interestModal = By.id("interest-modal");
    private final By interestConfirmBtn = By.id("interest-confirm-btn");
    private final By interestRunResults = By.id("interest-run-results");

    // Top Customers Report
    private final By richestName = By.id("richest-name");
    private final By richestTotal = By.id("richest-total");
    private final By topCustomersRows = By.cssSelector("#top-customers-body tr");

    // Logout Modal
    private final By sidebarLogoutBtn = By.cssSelector("#sidebar-nav button[onclick='openLogoutModal()']");
    private final By logoutModal = By.id("logout-modal");
    private final By confirmLogoutBtn = By.cssSelector("#logout-modal button[onclick='executeLogout()']");

    public AdminConsolePage(WebDriver driver) {
        super(driver);
    }

    public AdminConsolePage open(String baseUrl) {
        driver.get(baseUrl + "/admin.html");
        waitVisible(dashboardView);
        return this;
    }

    public AdminConsolePage navigateTo(String viewName) {
        click(By.cssSelector("#main-nav-links button[data-view='" + viewName + "']"));
        waitVisible(By.id("view-" + viewName));
        return this;
    }

    public boolean isDashboardActiveByDefault() {
        return isVisible(dashboardView);
    }

    // --- Customers Search ---
    public void searchCustomers(String query) {
        navigateTo("customers");
        type(customerSearchInput, query);
        click(customerSearchBtn);
    }

    public boolean isCustomerSearchErrorVisible() {
        return waitVisible(customerSearchError).isDisplayed();
    }

    public String getCustomerSearchErrorText() {
        return getText(customerSearchError);
    }

    public int getVisibleCustomerCount() {
        return driver.findElements(visibleCustomerRows).size();
    }

    // --- Accounts Filter, Freeze & Unfreeze ---
    public void filterAccountsByStatus(String status) {
        navigateTo("accounts");
        selectByValue(accFilterStatus, status);
        click(accApplyFiltersBtn);
    }

    public int getVisibleAccountCount() {
        return driver.findElements(visibleAccountRows).size();
    }

    public void openFreezeModalForAccount(String maskedAccount) {
        navigateTo("accounts");
        By freezeBtn = By.cssSelector("#accounts-table-body tr[data-acc='" + maskedAccount + "'] button[onclick='promptFreezeModal(this)']");
        click(freezeBtn);
        waitVisible(accountActionModal);
    }

    public void openUnfreezeModalForAccount(String maskedAccount) {
        navigateTo("accounts");
        By unfreezeBtn = By.cssSelector("#accounts-table-body tr[data-acc='" + maskedAccount + "'] button[onclick='promptUnfreezeModal(this)']");
        click(unfreezeBtn);
        waitVisible(accountActionModal);
    }

    public void submitFreezeOrUnfreezeReason(String reason) {
        type(accModalReason, reason);
        click(accModalConfirmBtn);
    }

    public boolean isReasonErrorVisible() {
        return waitVisible(accModalReasonError).isDisplayed();
    }

    public String getAccountStatusBadge(String maskedAccount) {
        waitHidden(accountActionModal);
        By badge = By.cssSelector("#accounts-table-body tr[data-acc='" + maskedAccount + "'] .status-badge");
        return getText(badge);
    }

    // --- Audit Log (US-24) ---
    public void filterAuditLog(String adminUserValue, String actionTypeValue) {
        navigateTo("audit-log");
        selectByValue(auditFilterUser, adminUserValue);
        selectByValue(auditFilterAction, actionTypeValue);
        click(auditApplyFiltersBtn);
    }

    public int getVisibleAuditRowCount() {
        return driver.findElements(visibleAuditRows).size();
    }

    public void openFirstVisibleAuditInspectModal() {
        click(firstVisibleAuditInspectBtn);
        waitVisible(auditModal);
    }

    public String getAuditModalHash() {
        return getText(auditModalHash);
    }

    public String getAuditModalIp() {
        return getText(auditModalIp);
    }

    public String getAuditModalDescription() {
        return getText(auditModalDesc);
    }

    // --- Interest Processing ---
    public void triggerMonthlyInterestSimulation() {
        navigateTo("interest-processing");
        click(runInterestTriggerBtn);
        waitVisible(interestModal);
        click(interestConfirmBtn);
        waitVisible(interestRunResults);
    }

    public String getInterestRunResultText() {
        return getText(interestRunResults);
    }

    // --- Top Customers Report ---
    public void openTopCustomersReport() {
        navigateTo("reports");
        waitVisible(richestName);
    }

    public String getRichestCustomerName() {
        return getText(richestName);
    }

    public String getRichestCustomerTotal() {
        return getText(richestTotal);
    }

    public int getRankedCustomersRowCount() {
        return driver.findElements(topCustomersRows).size();
    }

    // --- Admin Logout (US-03) ---
    public void logoutAndWaitForLoginRedirect() {
        click(sidebarLogoutBtn);
        waitVisible(logoutModal);
        click(confirmLogoutBtn);
        wait.until(ExpectedConditions.urlContains("index.html"));
    }
}
