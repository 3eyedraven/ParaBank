package com.qa.ui.steps;

import com.qa.common.ConfigReader;
import com.qa.ui.base.DriverFactory;
import com.qa.ui.pages.AccountsOverviewPage;
import com.qa.ui.pages.LoginPage;
import com.qa.ui.pages.OpenNewAccountPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;

public class ParaBankUiSteps {
    private LoginPage loginPage;
    private AccountsOverviewPage accountsOverviewPage;
    private OpenNewAccountPage openNewAccountPage;

    @Given("the user opens the ParaBank login page")
    public void openLoginPage() {
        loginPage = new LoginPage(DriverFactory.getDriver());
        loginPage.open();
    }

    @When("the user logs in with the default credentials")
    public void loginWithDefaultCredentials() {
        loginPage.loginAs(
                ConfigReader.getProperty("default.username"),
                ConfigReader.getProperty("default.password")
        );
    }

    @When("the user logs in with username {string} and password {string}")
    public void loginWithCredentials(String username, String password) {
        loginPage.loginAs(username, password);
    }

    @Then("the Accounts Overview page is displayed with a primary account")
    public void verifyAccountsOverview() {
        accountsOverviewPage = new AccountsOverviewPage(DriverFactory.getDriver());
        Assertions.assertTrue(accountsOverviewPage.isDisplayed(), "Accounts Overview should be displayed");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountNumber().isBlank(), "Primary account number should be visible");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountBalance().isBlank(), "Primary account balance should be visible");
    }

    @When("the user opens a new {word} account")
    public void openNewAccount(String accountType) {
        String sourceAccountId = accountsOverviewPage.getPrimaryAccountNumber();
        accountsOverviewPage.openNewAccount();
        openNewAccountPage = new OpenNewAccountPage(DriverFactory.getDriver());
        openNewAccountPage.openAccount(accountType, sourceAccountId);
    }

    @Then("a numeric new account ID is displayed")
    public void verifyNewAccountId() {
        Assertions.assertTrue(
                openNewAccountPage.getNewAccountId().matches("\\d+"),
                "The newly created account ID should be numeric"
        );
    }

    @Then("the ParaBank login error message is displayed")
    public void verifyLoginError() {
        Assertions.assertFalse(loginPage.getErrorMessage().isBlank(), "Login error message should be displayed");
    }
}
