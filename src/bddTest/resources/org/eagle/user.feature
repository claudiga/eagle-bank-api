Feature: User management

  Scenario: Create a new user
    Given a user wants to sign up for Eagle Bank
    When the user makes a POST request to /v1/users with all the required data
    Then a new user is created

  Scenario: Create a new user without supplying all required data
    When the user makes a POST request to /v1/users with required data missing
    Then the system returns a Bad Request status code and error message

  Scenario: User wants to fetch their user details
    Given a user has successfully authenticated
    When the user fetches their own user details
    Then the system fetches the user details

  Scenario: User wants to fetch the user details of another user
    Given a user has successfully authenticated
    When the user fetches another user's details
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to fetch the user details of a non-existent user
    Given a user has successfully authenticated
    When the user fetches a non-existent user's details
    Then the system returns a Not Found status code and error message

  Scenario: User wants to update their user details
    Given a user has successfully authenticated
    When the user updates their own user details
    Then the system updates the user details and returns the updated data

  Scenario: User wants to update another user's details
    Given a user has successfully authenticated
    When the user updates another user's details
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to update a non-existent user
    Given a user has successfully authenticated
    When the user updates a non-existent user
    Then the system returns a Not Found status code and error message

  Scenario: User wants to delete their user details
    Given a user has successfully authenticated
    When the user deletes their own user
    Then the system deletes their user

  Scenario: User wants to delete their user details and they have a bank account
    Given a user has successfully authenticated
    And the user has a bank account
    When the user deletes their own user
    Then the system returns a Conflict status code and error message

  Scenario: User wants to delete another user's details
    Given a user has successfully authenticated
    When the user deletes another user
    Then the system returns a Forbidden status code and error message

  Scenario: User wants to delete a non-existent user
    Given a user has successfully authenticated
    When the user deletes a non-existent user
    Then the system returns a Not Found status code and error message
