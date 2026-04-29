Feature: Fetch a single transaction

  Background:
    Given a user has successfully authenticated
    And the user has a bank account
    And the user has deposited 100.0 GBP

  Scenario: User wants to fetch a transaction on their bank account
    When the user fetches the transaction on their bank account
    Then the transaction details are returned

  Scenario: User wants to fetch a transaction on another user's bank account
    Given another authenticated user has a bank account
    When the user fetches a transaction on the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to fetch a transaction on a non-existent bank account
    When the user fetches a transaction on a non-existent bank account
    Then the system returns a Not Found status code and error message

  Scenario: User wants to fetch a non-existent transaction on their bank account
    When the user fetches a non-existent transaction on their bank account
    Then the system returns a Not Found status code and error message

  Scenario: User wants to fetch a transaction belonging to a different bank account
    Given the user has another bank account
    When the user fetches the transaction against the wrong bank account
    Then the system returns a Not Found status code and error message
