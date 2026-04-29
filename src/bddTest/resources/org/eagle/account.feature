Feature: Bank account management

  Background:
    Given a user has successfully authenticated

  Scenario: User wants to create a new bank account
    When the user creates a bank account with all the required data
    Then a new bank account is created and the account details are returned

  Scenario: User wants to create a new bank account without supplying all required data
    When the user creates a bank account with required data missing
    Then the system returns a Bad Request status code and error message

  Scenario: User wants to view their bank accounts
    Given the user has a bank account
    When the user lists their bank accounts
    Then all bank accounts associated with their userId are returned

  Scenario: User wants to fetch their bank account details
    Given the user has a bank account
    When the user fetches their bank account
    Then the system fetches the bank account details

  Scenario: User wants to fetch another user's bank account details
    Given another authenticated user has a bank account
    When the user fetches the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to fetch a non-existent bank account
    When the user fetches a non-existent bank account
    Then the system returns a Not Found status code and error message

  Scenario: User wants to update their bank account details
    Given the user has a bank account
    When the user updates their bank account
    Then the bank account is updated

  Scenario: User wants to update another user's bank account
    Given another authenticated user has a bank account
    When the user updates the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to update a non-existent bank account
    When the user updates a non-existent bank account
    Then the system returns a Not Found status code and error message

  Scenario: User deletes an existing bank account
    Given the user has a bank account
    When the user deletes their bank account
    Then the bank account is deleted

  Scenario: User wants to delete another user's bank account
    Given another authenticated user has a bank account
    When the user deletes the other user's bank account
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to delete a non-existent bank account
    When the user deletes a non-existent bank account
    Then the system returns a Not Found status code and error message
