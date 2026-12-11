package com.qa.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.stream.Collectors;

public class BillPayPage extends BasePage {
    private static final By BILL_PAY_LINK = By.cssSelector("#leftPanel a[href='billpay.htm']");
    private static final By SEND_PAYMENT_BUTTON = By.cssSelector("input[value='Send Payment']");
    private static final By VALIDATION_ERRORS = By.cssSelector("#rightPanel .error");

    public BillPayPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        click(BILL_PAY_LINK);
        waitForVisible(SEND_PAYMENT_BUTTON);
    }

    public List<String> submitEmptyFormAndGetValidationErrors() {
        click(SEND_PAYMENT_BUTTON);
        waitForVisible(VALIDATION_ERRORS);
        return driver.findElements(VALIDATION_ERRORS).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .map(String::trim)
                .filter(message -> !message.isEmpty())
                .collect(Collectors.toList());
    }
}
