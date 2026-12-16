@generated @draft @login
Feature: As A Registered Customer I Want To Log In To The Playwright Playground Shop Using My Email And Password Verify Successful Login Invalid Password Empty Email Empty Password And Logout
  # Source requirement: As a registered customer, I want to log in to the Playwright Playground shop using my email and password. Verify successful login, invalid password, empty email, empty password, and logout.
  # Generated locally from deterministic templates; review before execution.

  Scenario: Sign in with valid credentials
    Given I am on the application
    When I submit valid login credentials
    Then the account dashboard should be visible

  Scenario: Reject invalid sign-in credentials
    Given I am on the application
    When I submit invalid login credentials
    Then an authentication error should be visible

  Scenario: Reject login with an empty email
    Given I am on the application
    When I submit login with an empty email and a valid password
    Then the login form should reject the missing email

  Scenario: Reject login with an empty password
    Given I am on the application
    When I submit login with a valid email and an empty password
    Then the login form should reject the missing password

  Scenario: Customer logs out successfully
    Given I am signed in to the application
    When I sign out of the account
    Then I should see the sign-in option

