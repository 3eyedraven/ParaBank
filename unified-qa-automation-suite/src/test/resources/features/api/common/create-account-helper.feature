@ignore
Feature: Reusable ParaBank account creation

  Scenario: Create account for the supplied customer
    Given url baseUrl
    And path 'createAccount'
    And param customerId = customerId
    And param newAccountType = newAccountType
    And param fromAccountId = fromAccountId
    When method post
    Then status 200
    And match response == read('classpath:schemas/account-schema.json')
    * def newAccountId = response.id
