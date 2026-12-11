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

public class OpenNewAccountPage extends BasePage {
    private static final By ACCOUNT_TYPE = By.id("type");
    private static final By SOURCE_ACCOUNT = By.id("fromAccountId");
    private static final By OPEN_ACCOUNT_BUTTON = By.cssSelector("input[value='Open New Account']");
    private static final By NEW_ACCOUNT_ID = By.cssSelector("#rightPanel a[href*='activity.htm?id=']");
    private static final By SOURCE_ACCOUNT_OPTIONS = By.cssSelector("#fromAccountId option");
    private final WebDriverWait wait;

    public OpenNewAccountPage(WebDriver driver) {
        super(driver);
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(ConfigReader.getIntProperty("explicit.wait.seconds"))
        );
    }

    public void openAccount(String accountType, String sourceAccountId) {
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(ACCOUNT_TYPE)))
                .selectByVisibleText(accountType.toUpperCase());

        wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(SOURCE_ACCOUNT_OPTIONS, 0));
        Select sourceAccountDropdown = new Select(wait.until(
                ExpectedConditions.visibilityOfElementLocated(SOURCE_ACCOUNT)
        ));
        List<WebElement> options = sourceAccountDropdown.getOptions();
        boolean sourceAccountExists = sourceAccountId != null
                && !sourceAccountId.isBlank()
                && options.stream().anyMatch(option -> sourceAccountId.equals(option.getAttribute("value")));
        if (sourceAccountExists) {
            sourceAccountDropdown.selectByValue(sourceAccountId);
        } else {
            sourceAccountDropdown.selectByIndex(0);
        }

        click(OPEN_ACCOUNT_BUTTON);
        wait.until(ExpectedConditions.visibilityOfElementLocated(NEW_ACCOUNT_ID));
        wait.until(driver -> driver.findElement(NEW_ACCOUNT_ID).getText().trim().matches("\\d+"));
    }

    public String getNewAccountId() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(NEW_ACCOUNT_ID)).getText().trim();
    }
}
