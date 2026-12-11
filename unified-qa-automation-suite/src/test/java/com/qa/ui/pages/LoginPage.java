package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {
    private static final By USERNAME = By.cssSelector("input[name='username']");
    private static final By PASSWORD = By.cssSelector("input[name='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("input[value='Log In']");
    private static final By ERROR_MESSAGE = By.cssSelector("#rightPanel p.error");
    private static final By LOGIN_ERROR_MARKER = By.cssSelector("#rightPanel p.error");
    private static final By REGISTER_LINK = By.linkText("Register");
    private static final By FIRST_NAME = By.id("customer.firstName");
    private static final By LAST_NAME = By.id("customer.lastName");
    private static final By STREET = By.id("customer.address.street");
    private static final By CITY = By.id("customer.address.city");
    private static final By STATE = By.id("customer.address.state");
    private static final By ZIP_CODE = By.id("customer.address.zipCode");
    private static final By PHONE_NUMBER = By.id("customer.phoneNumber");
    private static final By SSN = By.id("customer.ssn");
    private static final By REGISTRATION_USERNAME = By.id("customer.username");
    private static final By REGISTRATION_PASSWORD = By.id("customer.password");
    private static final By REPEATED_PASSWORD = By.id("repeatedPassword");
    private static final By REGISTER_BUTTON = By.cssSelector("input[value='Register']");
    private static final By ACCOUNTS_OVERVIEW_LINK = By.linkText("Accounts Overview");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        driver.get(ConfigReader.getProperty("ui.base.url"));
    }

    public void loginAs(String user, String pass) {
        type(USERNAME, user);
        type(PASSWORD, pass);
        click(LOGIN_BUTTON);
    }

    public void loginWithInvalidCredentials(String user, String pass) {
        loginAs(user, pass);
    }

    public String getErrorMessage() {
        return getText(ERROR_MESSAGE);
    }

    public boolean isLoginErrorDisplayed() {
        return !driver.findElements(LOGIN_ERROR_MARKER).isEmpty()
                && driver.findElement(LOGIN_ERROR_MARKER).isDisplayed();
    }

    public void registerAndNavigateToOverview(String username, String password) {
        click(REGISTER_LINK);
        type(FIRST_NAME, "John");
        type(LAST_NAME, "Doe");
        type(STREET, "100 Main St");
        type(CITY, "Austin");
        type(STATE, "TX");
        type(ZIP_CODE, "78701");
        type(PHONE_NUMBER, "5551234567");
        type(SSN, "123-45-6789");
        type(REGISTRATION_USERNAME, username);
        type(REGISTRATION_PASSWORD, password);
        type(REPEATED_PASSWORD, password);
        click(REGISTER_BUTTON);

        // ParaBank auto-logs in after registration on a Welcome screen;
        // click Accounts Overview so #showOverview loads for the next step.
        click(ACCOUNTS_OVERVIEW_LINK);
    }
}
