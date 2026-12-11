package com.qa.ui.steps;

import com.qa.common.ConfigReader;
import com.qa.ui.base.DriverFactory;
import com.qa.ui.pages.AccountsOverviewPage;
import com.qa.ui.pages.BillPayPage;
import com.qa.ui.pages.FindTransactionsPage;
import com.qa.ui.pages.LoginPage;
import com.qa.ui.pages.OpenNewAccountPage;
import com.qa.ui.pages.TransferFundsPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;

import java.math.BigDecimal;
import java.util.List;

public class ParaBankUiSteps {
    private LoginPage loginPage;
    private AccountsOverviewPage accountsOverviewPage;
    private OpenNewAccountPage openNewAccountPage;
    private TransferFundsPage transferFundsPage;
    private BillPayPage billPayPage;
    private FindTransactionsPage findTransactionsPage;
    private List<String> billPayValidationErrors;
    private String selectedAccountId;

    @Given("the user opens the ParaBank login page")
    public void openLoginPage() {
        loginPage = new LoginPage(DriverFactory.getDriver());
        loginPage.open();
    }

    @When("the user logs in with invalid username {string} and password {string}")
    public void loginWithInvalidCredentials(String username, String password) {
        loginPage.loginWithInvalidCredentials(username, password);
    }

    @Then("the Accounts Overview page is displayed with a primary account")
    public void verifyAccountsOverview() {
        accountsOverviewPage = new AccountsOverviewPage(DriverFactory.getDriver());
        Assertions.assertTrue(accountsOverviewPage.isDisplayed(), "Accounts Overview should be displayed");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountNumber().isBlank(), "Primary account number should be visible");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountBalance().isBlank(), "Primary account balance should be visible");
    }

    @Then("the login error message is displayed")
    public void verifyLoginError() {
        Assertions.assertTrue(loginPage.isLoginErrorDisplayed(), "Login error should be visible");
        Assertions.assertTrue(
                loginPage.getErrorMessage().contains("username and password could not be verified"),
                "The error should explain that the credentials could not be verified"
        );
    }

    @Then("the account list and balances are displayed")
    public void verifyAccountListAndBalances() {
        verifyAccountsOverview();
        Assertions.assertFalse(
                accountsOverviewPage.getAccountNumbersWithAvailableBalanceAtLeast(BigDecimal.ZERO).isEmpty(),
                "At least one account row with a balance should be displayed"
        );
    }

    @When("the user opens activity for the primary account")
    public void openPrimaryAccountActivity() {
        accountsOverviewPage = getAccountsOverviewPage();
        selectedAccountId = accountsOverviewPage.getPrimaryAccountNumber();
        accountsOverviewPage.openAccountActivity(selectedAccountId);
    }

    @Then("the Account Activity page for that account is displayed")
    public void verifyAccountActivity() {
        Assertions.assertTrue(
                accountsOverviewPage.isAccountActivityDisplayedFor(selectedAccountId),
                "Account Activity should be displayed for account " + selectedAccountId
        );
    }

    @When("the user opens a new {word} account using an eligible funding account")
    public void openNewAccount(String accountType) {
        accountsOverviewPage = getAccountsOverviewPage();
        List<String> eligibleAccounts = accountsOverviewPage
                .getAccountNumbersWithAvailableBalanceAtLeast(new BigDecimal("100"));
        Assertions.assertFalse(eligibleAccounts.isEmpty(), "An account with at least $100 available is required");

        accountsOverviewPage.openNewAccount();
        openNewAccountPage = new OpenNewAccountPage(DriverFactory.getDriver());
        openNewAccountPage.openAccount(accountType, eligibleAccounts.get(0));
    }

    @Then("a numeric new account ID is displayed")
    public void verifyNewAccountId() {
        Assertions.assertTrue(
                openNewAccountPage.getNewAccountId().matches("\\d+"),
                "The newly created account ID should be numeric"
        );
    }

    @Given("a one-dollar transfer exists between two funded accounts")
    public void createOneDollarTransferForSearch() {
        accountsOverviewPage = getAccountsOverviewPage();
        List<String> fundedAccounts = accountsOverviewPage
                .getAccountNumbersWithAvailableBalanceAtLeast(BigDecimal.ONE);
        Assertions.assertTrue(fundedAccounts.size() >= 2, "Two funded accounts are required for a transfer");

        transferFundsPage = new TransferFundsPage(DriverFactory.getDriver());
        transferFundsPage.open();
        transferFundsPage.transfer("1", fundedAccounts.get(0), fundedAccounts.get(1));
        selectedAccountId = fundedAccounts.get(1);
        Assertions.assertTrue(
                transferFundsPage.getTransferConfirmation().contains("Transfer Complete!"),
                "The setup transfer should complete"
        );
    }

    @When("the user transfers {string} between two funded accounts")
    public void transferBetweenFundedAccounts(String amount) {
        accountsOverviewPage = getAccountsOverviewPage();
        List<String> fundedAccounts = accountsOverviewPage
                .getAccountNumbersWithAvailableBalanceAtLeast(new BigDecimal(amount));
        Assertions.assertTrue(fundedAccounts.size() >= 2, "Two funded accounts are required for a transfer");
        transferFundsPage = new TransferFundsPage(DriverFactory.getDriver());
        transferFundsPage.open();
        transferFundsPage.transfer(amount, fundedAccounts.get(0), fundedAccounts.get(1));
    }

    @Then("the transfer completion confirmation is displayed")
    public void verifyTransferComplete() {
        Assertions.assertTrue(
                transferFundsPage.getTransferConfirmation().contains("Transfer Complete!"),
                "The Transfer Complete confirmation should be displayed"
        );
    }

    @When("the user submits the empty Bill Pay form")
    public void submitEmptyBillPayForm() {
        billPayPage = new BillPayPage(DriverFactory.getDriver());
        billPayPage.open();
        billPayValidationErrors = billPayPage.submitEmptyFormAndGetValidationErrors();
    }

    @Then("required Bill Pay validation messages are displayed")
    public void verifyBillPayRequiredMessages() {
        for (String expected : List.of(
                "Payee name is required.",
                "Address is required.",
                "City is required.",
                "State is required.",
                "Zip Code is required.",
                "Phone number is required.",
                "Account number is required.",
                "The amount cannot be empty."
        )) {
            Assertions.assertTrue(
                    billPayValidationErrors.contains(expected),
                    "Expected Bill Pay validation: " + expected
            );
        }
    }

    @When("the user searches the destination account for transactions with amount {string}")
    public void searchTransactionsByAmount(String amount) {
        findTransactionsPage = new FindTransactionsPage(DriverFactory.getDriver());
        findTransactionsPage.open();
        findTransactionsPage.searchByAmount(selectedAccountId, amount);
    }

    @Then("a matching one-dollar transaction is displayed")
    public void verifyOneDollarTransaction() {
        List<String> transactionRows = findTransactionsPage.getTransactionRows();
        Assertions.assertFalse(transactionRows.isEmpty(), "At least one matching transaction should be displayed");
        Assertions.assertTrue(
                transactionRows.stream().anyMatch(row -> row.contains("$1.00")),
                "A matching transaction row should display $1.00"
        );
    }

    @When("the user logs in with the default credentials")
    public void loginWithDefaultCredentials() {
        String username = ConfigReader.get("default.username");
        String password = ConfigReader.get("default.password");
        loginPage.loginAs(username, password);
    }

    private AccountsOverviewPage getAccountsOverviewPage() {
        if (accountsOverviewPage == null) {
            accountsOverviewPage = new AccountsOverviewPage(DriverFactory.getDriver());
        }
        return accountsOverviewPage;
    }
}
