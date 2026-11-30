package com.depi.bank.ui.tests;

import com.depi.bank.ui.base.BaseUiTest;
import com.depi.bank.ui.pages.ErrorPage;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Automated UI tests for 403/404 Security Views, Responsiveness (NFR-06), and Accessibility Labels (NFR-12)
 * Traceability: US-04, US-25, TC-UI-01, TC-UI-03
 */
public class SecurityAndResponsiveUiTest extends BaseUiTest {

    @Test(priority = 1, description = "Verify 403 Access Denied page renders and Contact Admin ticket works (US-04, US-25)")
    public void test403AccessDeniedAndSupportTicket() {
        ErrorPage errorPage = new ErrorPage(driver).open403(baseUrl);
        Assert.assertEquals(errorPage.get403Code(), "403");
        Assert.assertTrue(errorPage.get403Title().equalsIgnoreCase("Access Denied"));

        String confirmation = errorPage.submitAdminSupportTicket();
        Assert.assertTrue(confirmation.contains("Ticket #SR-89241 created"));
    }

    @Test(priority = 2, description = "Verify 404 Page Not Found renders and network status toast works (US-04, SEC-02)")
    public void test404PageNotFoundAndStatusCheck() {
        ErrorPage errorPage = new ErrorPage(driver).open404(baseUrl);
        String notice = errorPage.verifyNetworkStatusOn404();
        Assert.assertTrue(notice.contains("BTS Core Ledger: Operational"));
    }

    @Test(priority = 3, description = "Verify Login page renders cleanly at Desktop 1366px and Mobile 375px viewports (NFR-06, TC-UI-01)")
    public void testResponsiveViewportsDesktopAndMobile() {
        driver.get(baseUrl + "/index.html");

        // Desktop 1366x768
        driver.manage().window().setSize(new Dimension(1366, 768));
        Assert.assertTrue(driver.findElement(By.id("signin-email")).isDisplayed());
        Assert.assertTrue(driver.findElement(By.id("signin-password")).isDisplayed());

        // Mobile 375x812
        driver.manage().window().setSize(new Dimension(375, 812));
        Assert.assertTrue(driver.findElement(By.id("signin-email")).isDisplayed());
        Assert.assertTrue(driver.findElement(By.id("signin-password")).isDisplayed());
        Assert.assertTrue(driver.findElement(By.id("tab-signup-btn")).isDisplayed());
    }

    @Test(priority = 4, description = "Verify form inputs on Auth, Customer Transfer, and Admin Accounts are bound to <label for=...> (NFR-12, TC-UI-03)")
    public void testAccessibilityLabelBindings() {
        String[][] pagesAndInputs = {
                {"/index.html", "signin-email", "signin-password"},
                {"/customer.html", "transfer-from-account", "transfer-recipient-account", "transfer-amount", "statementStartDate", "statementEndDate", "inputProfileName", "inputProfilePhone"},
                {"/admin.html", "customer-search-input", "acc-filter-number", "acc-filter-type", "acc-filter-status", "acc-filter-min", "acc-filter-max", "acc-modal-reason"}
        };

        for (String[] entry : pagesAndInputs) {
            driver.get(baseUrl + entry[0]);
            for (int i = 1; i < entry.length; i++) {
                String inputId = entry[i];
                List<WebElement> labels = driver.findElements(By.cssSelector("label[for='" + inputId + "']"));
                Assert.assertFalse(labels.isEmpty(),
                        "Accessibility violation (TC-UI-03): Missing <label for='" + inputId + "'> on " + entry[0]);
            }
        }
    }
}
