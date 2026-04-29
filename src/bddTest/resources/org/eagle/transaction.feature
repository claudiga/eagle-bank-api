Feature: Transactions

  Background:
    Given a user has successfully authenticated
    And the user has a bank account

  Scenario: User wants to deposit money into their bank account
    When the user deposits 100.0 GBP
    Then the deposit is registered against the account
    And the account balance is 100.0

  Scenario: User wants to withdraw money from their bank account
    Given the user has deposited 200.0 GBP
    When the user withdraws 75.0 GBP
    Then the withdrawal is registered against the account
    And the account balance is 125.0

  Scenario: User wants to withdraw money from their bank account but they have insufficient funds
    When the user withdraws 50.0 GBP
    Then the system returns an Unprocessable Entity status code and error message

  Scenario: User wants to deposit or withdraw money into another user's bank account
    Given another authenticated user has a bank account
    When the user deposits into the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to deposit money into a non-existent bank account
    When the user deposits into a non-existent bank account
    Then the system returns a Not Found status code and error message

  Scenario: User wants to deposit money without supplying all required data
    When the user posts a transaction with required data missing
    Then the system returns a Bad Request status code and error message

  Scenario: User wants to view all transactions on their bank account
    Given the user has deposited 100.0 GBP
    When the user lists all transactions on their bank account
    Then the transactions are returned

  Scenario: User wants to view all transactions on another user's bank account
    Given another authenticated user has a bank account
    When the user lists all transactions on the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to view all transactions on a non-existent bank account
    When the user lists all transactions on a non-existent bank account
    Then the system returns a Not Found status code and error message
