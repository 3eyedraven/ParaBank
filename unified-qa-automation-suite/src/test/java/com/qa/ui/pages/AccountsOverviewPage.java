package com.qa.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class AccountsOverviewPage extends BasePage {
    private static final By OVERVIEW_TITLE = By.cssSelector("#showOverview h1.title");
    private static final By PRIMARY_ACCOUNT_NUMBER = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(1) a");
    private static final By PRIMARY_ACCOUNT_BALANCE = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(2)");
    private static final By OPEN_NEW_ACCOUNT_LINK = By.linkText("Open New Account");

    public AccountsOverviewPage(WebDriver driver) {
        super(driver);
    }

    public boolean isDisplayed() {
        return "Accounts Overview".equalsIgnoreCase(getText(OVERVIEW_TITLE));
    }

    public String getPrimaryAccountNumber() {
        return getText(PRIMARY_ACCOUNT_NUMBER);
    }

    public String getPrimaryAccountBalance() {
        return getText(PRIMARY_ACCOUNT_BALANCE);
    }

    public void openNewAccount() {
        click(OPEN_NEW_ACCOUNT_LINK);
    }
}
