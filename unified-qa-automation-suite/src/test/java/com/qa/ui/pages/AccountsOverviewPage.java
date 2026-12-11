package com.qa.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

public class AccountsOverviewPage extends BasePage {
    private static final By OVERVIEW_TITLE = By.cssSelector("#showOverview h1.title");
    private static final By PRIMARY_ACCOUNT_NUMBER = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(1) a");
    private static final By PRIMARY_ACCOUNT_BALANCE = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(2)");
    private static final By OPEN_NEW_ACCOUNT_LINK = By.linkText("Open New Account");
    private static final By ACCOUNT_ROWS = By.cssSelector("#accountTable tbody tr");
    private static final By ACCOUNT_NUMBER_LINKS = By.cssSelector("td:first-child a");
    private static final By ACTIVITY_ACCOUNT_LINKS =
            By.cssSelector("#accountTable tbody tr td:first-child a[href*='activity.htm?id=']");
    private static final By AVAILABLE_BALANCE = By.cssSelector("td:nth-child(3)");
    private static final By ACCOUNT_ACTIVITY_TITLE = By.cssSelector("#rightPanel h1.title");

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

    public List<String> getAccountNumbersWithAvailableBalanceAtLeast(BigDecimal minimumBalance) {
        waitForVisible(ACCOUNT_ROWS);
        return driver.findElements(ACCOUNT_ROWS).stream()
                .filter(row -> !row.findElements(ACCOUNT_NUMBER_LINKS).isEmpty())
                .filter(row -> new BigDecimal(row.findElement(AVAILABLE_BALANCE).getText()
                        .replace("$", "").replace(",", "").trim()).compareTo(minimumBalance) >= 0)
                .map(row -> row.findElement(ACCOUNT_NUMBER_LINKS).getText().trim())
                .collect(Collectors.toList());
    }

    public void openAccountActivity(String accountNumber) {
        waitForVisible(ACCOUNT_NUMBER_LINKS);
        List<WebElement> accountLinks = driver.findElements(ACTIVITY_ACCOUNT_LINKS);
        accountLinks.stream()
                .filter(link -> accountNumber.equals(link.getText().trim()))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Account not found in overview: " + accountNumber))
                .click();
        waitForVisible(ACCOUNT_ACTIVITY_TITLE);
    }

    public boolean isAccountActivityDisplayedFor(String accountNumber) {
        return driver.getTitle().contains("Account Activity")
                && driver.getCurrentUrl().contains("activity.htm?id=" + accountNumber);
    }

    public void openNewAccount() {
        click(OPEN_NEW_ACCOUNT_LINK);
    }
}
