package com.depi.bank.ui.tests;

import com.depi.bank.ui.base.BaseUiTest;
import com.depi.bank.ui.pages.AuthPage;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Automated UI tests for Authentication, Lockout Notice, and Registration Rules
 * Traceability: US-01, US-02, AUTH-01, AUTH-05, AUTH-06, TC-REG-02, TC-AUTH-01, TC-AUTH-02
 */
public class AuthUiTest extends BaseUiTest {

    @Test(priority = 1, description = "Verify lockout security notice is displayed on Login screen (US-02, AUTH-06)")
    public void testLockoutSecurityNoticeVisible() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        String notice = auth.getLockoutNoticeText();
        Assert.assertTrue(notice.contains("15 minutes") && notice.contains("5 consecutive failed login attempts"),
                "Expected 15-minute / 5-attempt lockout notice, got: " + notice);
    }

    @Test(priority = 2, description = "Verify live password complexity checklist on Sign Up tab (US-01, TC-REG-02)")
    public void testLivePasswordComplexityChecklist() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        auth.switchToSignUp();

        auth.enterSignUpPassword("abc");
        Assert.assertFalse(auth.isPasswordRuleSatisfied("len"), "Length rule should fail for 'abc'");
        Assert.assertFalse(auth.isPasswordRuleSatisfied("upper"), "Uppercase rule should fail for 'abc'");
        Assert.assertFalse(auth.isPasswordRuleSatisfied("num"), "Number rule should fail for 'abc'");
        Assert.assertFalse(auth.isPasswordRuleSatisfied("sym"), "Symbol rule should fail for 'abc'");

        auth.enterSignUpPassword("Secure@123");
        Assert.assertTrue(auth.isPasswordRuleSatisfied("len"), "Length rule should pass");
        Assert.assertTrue(auth.isPasswordRuleSatisfied("upper"), "Uppercase rule should pass");
        Assert.assertTrue(auth.isPasswordRuleSatisfied("num"), "Number rule should pass");
        Assert.assertTrue(auth.isPasswordRuleSatisfied("sym"), "Symbol rule should pass");
    }

    @Test(priority = 3, description = "Verify invalid credentials error banner and 5-attempt lockout (TC-AUTH-01)")
    public void testInvalidLoginAndFiveAttemptLockout() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        String targetEmail = "tarek.mansour@example.com";

        for (int i = 1; i <= 4; i++) {
            auth.login(targetEmail, "WrongPass" + i);
            Assert.assertTrue(auth.isErrorBannerVisible());
            Assert.assertTrue(auth.getErrorBannerMessage().contains("Invalid email or password"),
                    "Expected generic error on attempt " + i);
        }

        // 5th consecutive failed attempt triggers 15-minute lockout
        auth.login(targetEmail, "WrongPass5");
        Assert.assertTrue(auth.isErrorBannerVisible());
        Assert.assertTrue(auth.getErrorBannerMessage().contains("locked for 15 minutes"),
                "Expected lockout message on 5th failed attempt, got: " + auth.getErrorBannerMessage());
    }

    @Test(priority = 4, description = "Verify valid Customer login redirects to customer.html (TC-AUTH-02)")
    public void testValidCustomerLoginRedirect() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        auth.login("tarek.mansour@example.com", "Customer@123");
        auth.waitForRedirectTo("customer.html");
        Assert.assertTrue(driver.getCurrentUrl().contains("customer.html"));
    }

    @Test(priority = 5, description = "Verify valid Admin login redirects to admin.html (US-02, US-21)")
    public void testValidAdminLoginRedirect() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        auth.login("admin@bts.com", "Admin@123");
        auth.waitForRedirectTo("admin.html");
        Assert.assertTrue(driver.getCurrentUrl().contains("admin.html"));
    }

    @Test(priority = 6, description = "Verify new Customer registration switches back to Login with pre-filled email (US-01)")
    public void testCustomerRegistrationFlow() {
        AuthPage auth = new AuthPage(driver).open(baseUrl).clearLocalStorage();
        String email = "mona.hassan@example.com";
        auth.registerCustomer("Mona Hassan", email, "Secure@123", "+201001234567");

        Assert.assertTrue(auth.getToastMessage().contains("Account created for Mona Hassan"));
        Assert.assertEquals(auth.getPreFilledSignInEmail(), email);
    }
}
