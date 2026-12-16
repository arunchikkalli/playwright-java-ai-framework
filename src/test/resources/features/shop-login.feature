@shop @login
Feature: Shop customer login

  Scenario: Customer logs in with valid credentials
    Given I am on the shop login page
    When I log in with valid credentials
    Then I should be successfully authenticated

  Scenario: Customer cannot log in with invalid credentials
    Given I am on the shop login page
    When I log in with invalid credentials
    Then I should see a login error
    And I should not be authenticated
