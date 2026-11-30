package com.depi.bank.ui.base;

import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * TestNG listener that logs concise pass/fail results and saves screenshots on failures.
 */
public class TestScreenshotListener implements ITestListener {

    @Override
    public void onTestSuccess(ITestResult result) {
        System.out.println("  [PASS] " + result.getTestClass().getRealClass().getSimpleName()
                + "." + result.getMethod().getMethodName());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String testName = result.getTestClass().getRealClass().getSimpleName()
                + "_" + result.getMethod().getMethodName();
        String path = null;
        if (result.getInstance() instanceof BaseUiTest baseTest) {
            path = baseTest.captureScreenshot(testName);
        }
        System.out.println("  [FAIL] " + testName
                + (path != null ? " -> Screenshot saved: " + path : ""));
    }
}
