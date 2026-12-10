@ignore
Feature: Reusable ParaBank authentication and account lookup

  Scenario: Authenticate customer and resolve primary account
    Given url baseUrl
    And path 'login', credentials.username, credentials.password
    When method get
    Then status 200
    And match response.id == '#number'
    * def customerId = response.id

    Given url baseUrl
    And path 'customers', customerId, 'accounts'
    When method get
    Then status 200
    And match response == '#[]'
    And match response[0].id == '#number'
    * def primaryAccountId = response[0].id
