package com.depi.bank.ui.pages;

import com.depi.bank.ui.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Page Object for index.html (Authentication & Registration Gateway).
 */
public class AuthPage extends BasePage {

    private final By tabSignInBtn = By.id("tab-signin-btn");
    private final By tabSignUpBtn = By.id("tab-signup-btn");
    private final By authTitle = By.id("auth-title");

    private final By signInEmail = By.id("signin-email");
    private final By signInPassword = By.id("signin-password");
    private final By signInSubmitBtn = By.cssSelector("#pane-signin button[type='submit']");
    private final By lockoutNote = By.id("lockout-note");
    private final By errorBanner = By.id("error-banner");
    private final By errorBannerMsg = By.id("error-banner-msg");

    private final By signUpName = By.id("signup-name");
    private final By signUpEmail = By.id("signup-email");
    private final By signUpPassword = By.id("signup-password");
    private final By signUpPhone = By.id("signup-phone");
    private final By signUpTerms = By.id("signup-terms");
    private final By signUpSubmitBtn = By.cssSelector("#pane-signup button[type='submit']");

    private final By ruleLenIcon = By.cssSelector("#rule-len .material-symbols-outlined");
    private final By ruleUpperIcon = By.cssSelector("#rule-upper .material-symbols-outlined");
    private final By ruleNumIcon = By.cssSelector("#rule-num .material-symbols-outlined");
    private final By ruleSymIcon = By.cssSelector("#rule-sym .material-symbols-outlined");

    private final By statusToast = By.id("status-toast");
    private final By statusToastMsg = By.id("status-toast-msg");

    public AuthPage(WebDriver driver) {
        super(driver);
    }

    public AuthPage open(String baseUrl) {
        driver.get(baseUrl + "/index.html");
        waitVisible(authTitle);
        return this;
    }

    public AuthPage clearLocalStorage() {
        ((JavascriptExecutor) driver).executeScript("localStorage.clear(); sessionStorage.clear();");
        return this;
    }

    public String getLockoutNoticeText() {
        return getText(lockoutNote);
    }

    public AuthPage switchToSignIn() {
        click(tabSignInBtn);
        waitVisible(signInEmail);
        return this;
    }

    public AuthPage switchToSignUp() {
        click(tabSignUpBtn);
        waitVisible(signUpName);
        return this;
    }

    public void login(String email, String password) {
        type(signInEmail, email);
        type(signInPassword, password);
        click(signInSubmitBtn);
    }

    public void waitForRedirectTo(String pageName) {
        wait.until(ExpectedConditions.urlContains(pageName));
    }

    public boolean isErrorBannerVisible() {
        return waitVisible(errorBanner).isDisplayed();
    }

    public String getErrorBannerMessage() {
        return getText(errorBannerMsg);
    }

    public void enterSignUpPassword(String password) {
        type(signUpPassword, password);
    }

    public boolean isPasswordRuleSatisfied(String rule) {
        By iconLocator = switch (rule) {
            case "len" -> ruleLenIcon;
            case "upper" -> ruleUpperIcon;
            case "num" -> ruleNumIcon;
            case "sym" -> ruleSymIcon;
            default -> throw new IllegalArgumentException("Unknown rule: " + rule);
        };
        return "check_circle".equals(getText(iconLocator));
    }

    public void registerCustomer(String fullName, String email, String password, String phone) {
        switchToSignUp();
        type(signUpName, fullName);
        type(signUpEmail, email);
        type(signUpPassword, password);
        if (phone != null && !phone.isEmpty()) {
            type(signUpPhone, phone);
        }
        if (!driver.findElement(signUpTerms).isSelected()) {
            click(signUpTerms);
        }
        click(signUpSubmitBtn);
    }

    public String getToastMessage() {
        waitVisible(statusToast);
        return getText(statusToastMsg);
    }

    public String getPreFilledSignInEmail() {
        return waitVisible(signInEmail).getAttribute("value");
    }
}
