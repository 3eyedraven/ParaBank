@ui
Feature: ParaBank user interface

  @smoke
  Scenario: Sign in, review accounts, and open a savings account
    Given the user opens the ParaBank login page
    When the user logs in with the default credentials
    Then the Accounts Overview page is displayed with a primary account
    When the user opens a new SAVINGS account
    Then a numeric new account ID is displayed

  @negative
  Scenario: Invalid credentials show a login error
    Given the user opens the ParaBank login page
    When the user logs in with username "invalid-user" and password "invalid-password"
    Then the ParaBank login error message is displayed
