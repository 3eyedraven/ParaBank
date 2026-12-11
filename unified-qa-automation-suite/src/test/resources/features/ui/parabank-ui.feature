@ui
Feature: ParaBank online banking UI

  @smoke @PB-LOGIN-001
  Scenario: Sign in with valid credentials
    Given the user opens the ParaBank login page
    When the user logs in with the default credentials
    Then the Accounts Overview page is displayed with a primary account

  @negative @PB-LOGIN-002
  Scenario: Reject invalid login credentials
    Given the user opens the ParaBank login page
    When the user logs in with invalid username "invalid-user" and password "invalid-password"
    Then the login error message is displayed

  Rule: Authenticated banking workflows

    Background:
      Given the user opens the ParaBank login page
      When the user logs in with the default credentials

    @smoke @regression @PB-ACCOUNTS-001
    Scenario: View account list and balances
      Then the account list and balances are displayed

    @regression @PB-ACCOUNTS-002
    Scenario: Open activity for an account from the overview
      When the user opens activity for the primary account
      Then the Account Activity page for that account is displayed

    @smoke @regression @PB-OPEN-001
    Scenario: Open a savings account
      When the user opens a new SAVINGS account using an eligible funding account
      Then a numeric new account ID is displayed

    @smoke @regression @PB-TRANSFER-001
    Scenario: Transfer one dollar between distinct funded accounts
      When the user transfers "1" between two funded accounts
      Then the transfer completion confirmation is displayed

    @negative @PB-BILL-001
    Scenario: Validate required fields on an empty Bill Pay form
      When the user submits the empty Bill Pay form
      Then required Bill Pay validation messages are displayed

    @regression @PB-FIND-001
    Scenario: Find a one-dollar transaction
      Given a one-dollar transfer exists between two funded accounts
      When the user searches the destination account for transactions with amount "1"
      Then a matching one-dollar transaction is displayed
