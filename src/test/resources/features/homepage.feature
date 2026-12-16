
Feature: QA Playground Homepage Validation

  As an automation engineer
  I want to validate the QA Playground homepage
  So that I can verify browser navigation and page loading

  @smoke @homepage
  Scenario: Verify QA Playground homepage

    Given I open the QA Playground homepage

    When the homepage has loaded

    Then the browser title should contain "QA Playground"

    And the current URL should contain "playwright-playground.com"

    And the main heading should be visible
