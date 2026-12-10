@api @smoke @regression
Feature: ParaBank API banking workflows

  Background:
    * url baseUrl
    * def accountSchema = read('classpath:schemas/account-schema.json')
    * def TestDataGenerator = Java.type('com.qa.common.TestDataGenerator')

  @smoke
  Scenario: Retrieve customer profile and accounts
    Given path 'customers', customerId
    When method get
    Then status 200
    And match response == read('classpath:schemas/customer-schema.json')

    Given path 'customers', customerId, 'accounts'
    When method get
    Then status 200
    And match each response contains accountSchema

  @smoke
  Scenario: Create, fund, transfer, and verify a new savings account
    * def account = call read('classpath:features/api/common/create-account-helper.feature') { customerId: '#(customerId)', newAccountType: 1, fromAccountId: '#(primaryAccountId)' }
    * def newAccountId = account.newAccountId
    * def amount = TestDataGenerator.randomAmount(100, 500)

    Given path 'deposit'
    And param accountId = newAccountId
    And param amount = amount
    When method post
    Then status 200

    Given path 'transfer'
    And param fromAccountId = primaryAccountId
    And param toAccountId = newAccountId
    And param amount = amount
    When method post
    Then status 200

    Given path 'accounts', newAccountId, 'transactions'
    When method get
    Then status 200
    And match response == '#[]'
    * def credits = karate.jsonPath(response, "$[?(@.amount > 0)]")
    * match credits == '#[]'
    * assert credits.length > 0

  @regression
  Scenario: Open a savings account, deposit, withdraw, and verify its contract
    * def account = call read('classpath:features/api/common/create-account-helper.feature') { customerId: '#(customerId)', newAccountType: 1, fromAccountId: '#(primaryAccountId)' }
    * def accountId = account.newAccountId

    Given path 'deposit'
    And param accountId = accountId
    And param amount = 100
    When method post
    Then status 200

    Given path 'withdraw'
    And param accountId = accountId
    And param amount = 25
    When method post
    Then status 200

    Given path 'accounts', accountId
    When method get
    Then status 200
    And match response == accountSchema
