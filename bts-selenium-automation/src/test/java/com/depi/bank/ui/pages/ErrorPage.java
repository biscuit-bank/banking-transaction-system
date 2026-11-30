package com.depi.bank.ui.pages;

import com.depi.bank.ui.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Page Object for 403.html and 404.html security error pages.
 */
public class ErrorPage extends BasePage {

    // 403 page
    private final By errorCode403 = By.id("error-code-403");
    private final By errorTitle403 = By.id("error-title-access-denied");
    private final By btnContactAdmin = By.id("btn-contact-admin");
    private final By modalContactAdmin = By.id("modal-contact-admin");
    private final By btnSubmitSupportTicket = By.id("btn-submit-support-ticket");
    private final By ticketSuccessMessage = By.id("ticket-success-message");

    // 404 page
    private final By btnHome404 = By.id("btn-home");
    private final By btnStatus404 = By.id("btn-status");
    private final By toast404 = By.id("status-toast");
    private final By toastMsg404 = By.id("toast-msg");

    public ErrorPage(WebDriver driver) {
        super(driver);
    }

    public ErrorPage open403(String baseUrl) {
        driver.get(baseUrl + "/403.html");
        waitVisible(errorCode403);
        return this;
    }

    public ErrorPage open404(String baseUrl) {
        driver.get(baseUrl + "/404.html");
        waitVisible(btnHome404);
        return this;
    }

    public String get403Code() {
        return getText(errorCode403);
    }

    public String get403Title() {
        return getText(errorTitle403);
    }

    public String submitAdminSupportTicket() {
        click(btnContactAdmin);
        waitVisible(modalContactAdmin);
        click(btnSubmitSupportTicket);
        return getText(ticketSuccessMessage);
    }

    public String verifyNetworkStatusOn404() {
        click(btnStatus404);
        waitVisible(toast404);
        return getText(toastMsg404);
    }
}
