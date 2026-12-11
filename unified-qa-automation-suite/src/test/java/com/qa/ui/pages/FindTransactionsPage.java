package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public class FindTransactionsPage extends BasePage {
    private static final By FIND_TRANSACTIONS_LINK = By.linkText("Find Transactions");
    private static final By ACCOUNT = By.id("accountId");
    private static final By AMOUNT = By.id("amount");
    private static final By FIND_BY_AMOUNT_BUTTON = By.id("findByAmount");
    private static final By RESULTS_HEADING = By.cssSelector("#rightPanel h1.title");
    private static final By RESULT_ROWS = By.cssSelector("#rightPanel table tbody tr");

    public FindTransactionsPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        click(FIND_TRANSACTIONS_LINK);
    }

    public void searchByAmount(String accountId, String amount) {
        Select accountDropdown = new Select(waitForVisible(ACCOUNT));
        new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getIntProperty("explicit.wait.seconds")))
                .until(ignored -> accountDropdown.getOptions().stream()
                        .anyMatch(option -> accountId.equals(option.getAttribute("value"))));
        accountDropdown.selectByValue(accountId);
        type(AMOUNT, amount);
        click(FIND_BY_AMOUNT_BUTTON);
        waitForVisible(RESULT_ROWS);
    }

    public List<String> getTransactionRows() {
        waitForVisible(RESULTS_HEADING);
        return driver.findElements(RESULT_ROWS).stream()
                .map(row -> row.getText().trim())
                .filter(text -> !text.isEmpty())
                .collect(Collectors.toList());
    }
}
