package com.qa.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

public class OpenNewAccountPage extends BasePage {
    private static final By ACCOUNT_TYPE = By.id("type");
    private static final By SOURCE_ACCOUNT = By.id("fromAccountId");
    private static final By OPEN_ACCOUNT_BUTTON = By.cssSelector("input[value='Open New Account']");
    private static final By NEW_ACCOUNT_ID = By.id("newAccountId");

    public OpenNewAccountPage(WebDriver driver) {
        super(driver);
    }

    public void openAccount(String accountType, String sourceAccountId) {
        new Select(waitForVisible(ACCOUNT_TYPE)).selectByVisibleText(accountType);
        new Select(waitForVisible(SOURCE_ACCOUNT)).selectByValue(sourceAccountId);
        click(OPEN_ACCOUNT_BUTTON);
    }

    public String getNewAccountId() {
        return getText(NEW_ACCOUNT_ID);
    }
}
