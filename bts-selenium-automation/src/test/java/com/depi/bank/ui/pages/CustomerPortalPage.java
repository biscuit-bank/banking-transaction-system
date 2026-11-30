package com.depi.bank.ui.pages;

import com.depi.bank.ui.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Page Object for customer.html (Customer Digital Banking Portal SPA).
 */
public class CustomerPortalPage extends BasePage {

    // Dashboard
    private final By dashboardGreeting = By.id("dashboardGreeting");
    private final By balanceDisplay = By.id("balanceDisplay");
    private final By toggleBalanceBtn = By.id("toggleBalanceBtn");
    private final By balanceToggleText = By.id("balanceToggleText");
    private final By dashQuotaText = By.id("dashQuotaText");
    private final By dashboardDepositBtn = By.cssSelector("#view-dashboard button[onclick='openDepositModal()']");
    private final By dashboardWithdrawBtn = By.cssSelector("#view-dashboard button[onclick='openWithdrawModal()']");

    // Accounts, Open New Account & Close Account Modals
    private final By acctQuotaCount = By.id("acctQuotaCount");
    private final By openNewAccountBtn = By.cssSelector("#view-accounts button[onclick='openNewAccountModal()']");
    private final By openNewAccountModal = By.id("openNewAccountModal");
    private final By newAccountType = By.id("newAccountType");
    private final By newAccountName = By.id("newAccountName");
    private final By newAccountTermGroup = By.id("newAccountTermGroup");
    private final By newAccountTerm = By.id("newAccountTerm");
    private final By newAccountDeposit = By.id("newAccountDeposit");
    private final By newAccountError = By.id("newAccountError");
    private final By newAccountSuccess = By.id("newAccountSuccess");
    private final By submitNewAccountBtn = By.id("btn-submit-new-account");
    private final By accountLimitMessage = By.id("accountLimitMessage");

    private final By closeStudentAccountBtn = By.cssSelector("button[onclick*=\"openCloseAccountModal('Student Checking Account'\"]");
    private final By closeAccountModal = By.id("closeAccountModal");
    private final By closeAccountSubtitle = By.id("closeAccountSubtitle");
    private final By confirmCloseAccountBtn = By.cssSelector("#closeAccountModal button[onclick='executeAccountClosure()']");

    // Logout Modal
    private final By sidebarLogoutBtn = By.cssSelector("aside button[onclick='openLogoutModal()']");
    private final By logoutModal = By.id("logoutModal");
    private final By confirmLogoutBtn = By.cssSelector("#logoutModal button[onclick='confirmLogout()']");

    // Quick Deposit / Withdraw Modal
    private final By quickActionModal = By.id("quickActionModal");
    private final By depositAmount = By.id("deposit-amount");
    private final By depositSubmitBtn = By.id("btn-deposit-submit");
    private final By depositValidationError = By.id("deposit-validation-error");
    private final By withdrawalAmount = By.id("withdrawal-amount");
    private final By withdrawalSubmitBtn = By.id("btn-withdrawal-submit");
    private final By withdrawalValidationError = By.id("withdrawal-validation-error");

    // Transfers & Review Modal
    private final By transferFromAccount = By.id("transfer-from-account");
    private final By transferRecipientAccount = By.id("transfer-recipient-account");
    private final By transferRecipientName = By.id("transfer-recipient-name");
    private final By transferType = By.id("transfer-type");
    private final By transferAmount = By.id("transfer-amount");
    private final By transferMemo = By.id("transfer-memo");
    private final By continueReviewBtn = By.id("btn-continue-review");
    private final By transferValidationError = By.id("transfer-validation-error");
    private final By transferValidationErrorMsg = By.id("transferFormErrorMessage");

    private final By transferReviewModal = By.id("transfer-review-modal");
    private final By reviewFee = By.id("reviewFee");
    private final By reviewTotalDebit = By.id("reviewTotalDebit");
    private final By reviewFeeExplanation = By.id("reviewFeeExplanation");
    private final By confirmTransferBtn = By.id("confirmTransferActionBtn");
    private final By transferSuccessStep = By.id("transferSuccessStep");
    private final By successRefId = By.id("successRefId");
    private final By successDebitedAmount = By.id("successDebitedAmount");

    // Statements
    private final By statementStartDate = By.id("statementStartDate");
    private final By statementEndDate = By.id("statementEndDate");
    private final By statementTypeFilter = By.id("statementTypeFilter");
    private final By applyFiltersBtn = By.id("btn-apply-filters");
    private final By resetFiltersBtn = By.id("btn-reset-filters");
    private final By statementFilterError = By.id("statementFilterError");
    private final By statementPageInfo = By.id("statementPageInfo");
    private final By nextPageBtn = By.id("btn-next-page");
    private final By prevPageBtn = By.id("btn-prev-page");
    private final By visibleStatementRows = By.cssSelector("#statementTableBody tr.statement-row:not(.hidden)");

    // Profile
    private final By profileEditBtn = By.id("profileEditBtn");
    private final By inputProfileName = By.id("inputProfileName");
    private final By inputProfilePhone = By.id("inputProfilePhone");
    private final By inputProfileEmail = By.id("inputProfileEmail");
    private final By profileNameError = By.id("profileNameError");
    private final By profilePhoneError = By.id("profilePhoneError");
    private final By saveProfileBtn = By.cssSelector("#profileEditActions button[type='submit']");
    private final By profileSuccessAlert = By.id("profileSuccessAlert");
    private final By headerUserName = By.id("headerUserName");

    public CustomerPortalPage(WebDriver driver) {
        super(driver);
    }

    public CustomerPortalPage open(String baseUrl) {
        driver.get(baseUrl + "/customer.html");
        waitVisible(dashboardGreeting);
        return this;
    }

    public CustomerPortalPage navigateTo(String viewName) {
        click(By.cssSelector("#sidebarNav button[data-view='" + viewName + "']"));
        waitVisible(By.id("view-" + viewName));
        return this;
    }

    // --- Dashboard ---
    public String getGreeting() {
        return getText(dashboardGreeting);
    }

    public String getTotalBalanceText() {
        return getText(balanceDisplay);
    }

    public void clickToggleBalance() {
        click(toggleBalanceBtn);
    }

    public String getToggleBalanceLabel() {
        return getText(balanceToggleText);
    }

    public String getDashboardQuotaText() {
        return getText(dashQuotaText);
    }

    // --- Open New Account ---
    public void openNewAccountModal() {
        navigateTo("accounts");
        click(openNewAccountBtn);
        waitVisible(openNewAccountModal);
    }

    public void selectNewAccountType(String typeValue) {
        selectByValue(newAccountType, typeValue);
    }

    public boolean isFixedDepositTermVisible() {
        return isVisible(newAccountTermGroup);
    }

    public void submitNewAccount(String typeValue, String nickname, String depositEgp, String fdTermMonths) {
        selectByValue(newAccountType, typeValue);
        type(newAccountName, nickname);
        if ("fixed".equals(typeValue) && fdTermMonths != null) {
            selectByValue(newAccountTerm, fdTermMonths);
        }
        type(newAccountDeposit, depositEgp);
        click(submitNewAccountBtn);
    }

    public String getNewAccountError() {
        return getText(newAccountError);
    }

    public String getNewAccountSuccess() {
        return getText(newAccountSuccess);
    }

    public boolean isAccountLimitReachedBannerVisible() {
        return isVisible(accountLimitMessage);
    }

    public boolean isSubmitNewAccountDisabled() {
        return !driver.findElement(submitNewAccountBtn).isEnabled();
    }

    // --- Close Zero-Balance Account (US-09) ---
    public String getAccountsQuotaCountText() {
        navigateTo("accounts");
        return getText(acctQuotaCount);
    }

    public String openAndConfirmStudentAccountClosure() {
        navigateTo("accounts");
        click(closeStudentAccountBtn);
        waitVisible(closeAccountModal);
        String subtitle = getText(closeAccountSubtitle);
        click(confirmCloseAccountBtn);
        String alertMsg = acceptAlertAndGetText();
        waitHidden(closeAccountModal);
        return subtitle + " | " + alertMsg;
    }

    public boolean isStudentAccountCloseButtonDisabled() {
        return !driver.findElement(closeStudentAccountBtn).isEnabled();
    }

    public String getStudentAccountCloseButtonText() {
        return driver.findElement(closeStudentAccountBtn).getText().trim();
    }

    // --- Logout (US-03) ---
    public void logoutAndWaitForLoginRedirect() {
        click(sidebarLogoutBtn);
        waitVisible(logoutModal);
        click(confirmLogoutBtn);
        wait.until(ExpectedConditions.urlContains("index.html"));
    }

    // --- Deposit & Withdraw ---
    public void openDepositModalFromDashboard() {
        navigateTo("dashboard");
        click(dashboardDepositBtn);
        waitVisible(quickActionModal);
    }

    public void submitDeposit(String amount) {
        type(depositAmount, amount);
        click(depositSubmitBtn);
    }

    public String getDepositValidationError() {
        return getText(depositValidationError);
    }

    public String acceptSimulationAlert() {
        return acceptAlertAndGetText();
    }

    public void openWithdrawalModalFromDashboard() {
        navigateTo("dashboard");
        click(dashboardWithdrawBtn);
        waitVisible(quickActionModal);
    }

    public void submitWithdrawal(String amount) {
        type(withdrawalAmount, amount);
        click(withdrawalSubmitBtn);
    }

    public String getWithdrawalValidationError() {
        return getText(withdrawalValidationError);
    }

    // --- Transfers ---
    public void fillAndSubmitTransfer(String sourceValue, String recipientAcc12, String recipientName,
                                      String networkValue, String amountEgp, String memo) {
        navigateTo("transactions");
        selectByValue(transferFromAccount, sourceValue);
        type(transferRecipientAccount, recipientAcc12);
        type(transferRecipientName, recipientName);
        selectByValue(transferType, networkValue);
        type(transferAmount, amountEgp);
        type(transferMemo, memo);
        click(continueReviewBtn);
    }

    public String getTransferValidationError() {
        waitVisible(transferValidationError);
        return getText(transferValidationErrorMsg);
    }

    public boolean isReviewModalVisible() {
        return waitVisible(transferReviewModal).isDisplayed();
    }

    public String getReviewFeeText() {
        return getText(reviewFee);
    }

    public String getReviewTotalDebitText() {
        return getText(reviewTotalDebit);
    }

    public String getReviewFeeExplanation() {
        return getText(reviewFeeExplanation);
    }

    public void confirmTransferInModal() {
        click(confirmTransferBtn);
        waitVisible(transferSuccessStep);
    }

    public String getSuccessReferenceId() {
        return getText(successRefId);
    }

    public String getSuccessDebitedAmount() {
        return getText(successDebitedAmount);
    }

    // --- Statements ---
    public void filterStatements(String startIsoDate, String endIsoDate, String typeValue) {
        navigateTo("statements");
        if (startIsoDate != null) setDateValue(statementStartDate, startIsoDate);
        if (endIsoDate != null) setDateValue(statementEndDate, endIsoDate);
        if (typeValue != null) selectByValue(statementTypeFilter, typeValue);
        click(applyFiltersBtn);
    }

    public void resetStatementFilters() {
        click(resetFiltersBtn);
    }

    public String getStatementFilterError() {
        return getText(statementFilterError);
    }

    public int getVisibleStatementRowCount() {
        List<WebElement> rows = driver.findElements(visibleStatementRows);
        return rows.size();
    }

    public String getStatementPageInfo() {
        return getText(statementPageInfo);
    }

    public void clickNextStatementPage() {
        click(nextPageBtn);
    }

    public void clickPrevStatementPage() {
        click(prevPageBtn);
    }

    // --- Profile ---
    public void editProfile(String newName, String newPhone) {
        navigateTo("profile");
        click(profileEditBtn);
        type(inputProfileName, newName);
        type(inputProfilePhone, newPhone);
        click(saveProfileBtn);
    }

    public String getProfileNameError() {
        return getText(profileNameError);
    }

    public String getProfilePhoneError() {
        return getText(profilePhoneError);
    }

    public boolean isProfileSuccessVisible() {
        return waitVisible(profileSuccessAlert).isDisplayed();
    }

    public String getHeaderUserName() {
        return getText(headerUserName);
    }

    public boolean isProfileEmailReadOnly() {
        navigateTo("profile");
        return driver.findElement(inputProfileEmail).getAttribute("readonly") != null;
    }
}
