package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class TransferFundsPage extends BasePage {
    private static final By AMOUNT = By.id("amount");
    private static final By FROM_ACCOUNT = By.id("fromAccountId");
    private static final By TO_ACCOUNT = By.id("toAccountId");
    private static final By TRANSFER_LINK = By.linkText("Transfer Funds");
    private static final By TRANSFER_BUTTON = By.cssSelector("input[type='submit'][value='Transfer']");
    private static final By TRANSFER_CONFIRMATION =
            By.xpath("//*[@id='rightPanel']//h1[contains(normalize-space(.), 'Transfer Complete')]");

    public TransferFundsPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        click(TRANSFER_LINK);
    }

    public void transfer(String amount, String fromAccountId, String toAccountId) {
        if (fromAccountId == null || toAccountId == null || fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Source and destination accounts must be different");
        }

        type(AMOUNT, amount);
        selectAccount(FROM_ACCOUNT, fromAccountId);
        selectAccount(TO_ACCOUNT, toAccountId);
        click(TRANSFER_BUTTON);
        new WebDriverWait(driver, Duration.ofSeconds(
                Math.max(ConfigReader.getIntProperty("explicit.wait.seconds"), 30)
        )).until(ExpectedConditions.visibilityOfElementLocated(TRANSFER_CONFIRMATION));
    }

    public String getTransferConfirmation() {
        return getText(TRANSFER_CONFIRMATION);
    }

    private void selectAccount(By locator, String accountId) {
        Select accountDropdown = new Select(waitForVisible(locator));
        new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getIntProperty("explicit.wait.seconds")))
                .until(ignored ->
                        accountDropdown.getOptions().stream()
                                .anyMatch(option -> matchesAccount(option, accountId))
                );

        List<WebElement> options = accountDropdown.getOptions();
        WebElement matchingOption = options.stream()
                .filter(option -> matchesAccount(option, accountId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Account is not available in transfer dropdown: " + accountId));
        String value = matchingOption.getAttribute("value");
        if (accountId.equals(value)) {
            accountDropdown.selectByValue(value);
        } else {
            accountDropdown.selectByVisibleText(matchingOption.getText().trim());
        }
    }

    private boolean matchesAccount(WebElement option, String accountId) {
        return accountId.equals(option.getAttribute("value"))
                || accountId.equals(option.getText().trim());
    }
}
