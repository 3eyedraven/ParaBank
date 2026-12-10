@api @negative @security @regression
Feature: ParaBank negative and authentication boundary checks

  Background:
    * url baseUrl

  @negative
  Scenario Outline: Reject invalid login credentials and unknown accounts
    * def endpointPath = requestType == 'login' ? ['login', username, password] : ['accounts', accountId]
    Given url baseUrl
    And path endpointPath
    When method get
    Then status 400

    Examples:
      | requestType | username       | password       | accountId |
      | login       | invalid-user   | invalid-pass   | 0         |
      | login       | john           | invalid-pass   | 0         |
      | account     | unused         | unused         | 999999999 |

  @negative
  Scenario: Reject a transfer to a non-existent account
    Given path 'transfer'
    And param fromAccountId = primaryAccountId
    And param toAccountId = 9999999
    And param amount = 50
    When method post
    Then status 400

  @security
  Scenario: Reject requests to the JWT profile endpoint without authorization
    * configure headers = { 'Accept': 'application/json' }
    Given url jwtAuthUrl
    And path 'auth', 'me'
    When method get
    Then status 401

  @security
  Scenario: Reject a tampered JWT at the profile endpoint
    * configure headers = { 'Accept': 'application/json', 'Authorization': 'Bearer invalid.jwt.token' }
    Given url jwtAuthUrl
    And path 'auth', 'me'
    When method get
    Then assert responseStatus == 401 || responseStatus == 500
    And match response.message contains 'token'
