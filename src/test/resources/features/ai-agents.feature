@ai @agents
Feature: AI agent orchestration demonstration
  Scenario: Ask agents to plan a checkout requirement
    When AI agents plan tests for "Checkout supports guest users and saved addresses"

  Scenario: Ask regression agent to review a change
    When AI agents review the change "Checkout payment validation was updated"

  Scenario: Ask code review agent to review a step definition
    When AI agents review the code "page.locator(\"//div[@class='btn']\").click();"

  Scenario: Ask locator intelligence agent to inspect page evidence
    When AI agents inspect locators for "button Submit, input email placeholder Email address, label Password"
