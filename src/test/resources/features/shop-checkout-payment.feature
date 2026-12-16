@generated @draft @shop @checkout
Feature: Shop checkout proceeds to payment
  # Requirement source: supplied business flow for Aurora OLED TV.
  # Credentials are intentionally read from environment variables, never stored in this feature.

  Scenario: Sign in, add Aurora OLED TV to cart, choose store pickup, and reach payment
    Given I open the shop page
    When I sign in with the configured QA account
    And I search for product "Aurora OLED TV"
    And I add "Aurora OLED TV" to the cart
    And I open the cart and proceed to checkout
    And I enter the delivery details:
      | fullName       | ${QA_SHOP_FULL_NAME}       |
      | streetAddress  | ${QA_SHOP_STREET_ADDRESS}  |
      | city           | ${QA_SHOP_CITY}            |
      | postcode       | ${QA_SHOP_POSTCODE}        |
      | country        | ${QA_SHOP_COUNTRY}         |
    And I select the delivery method "Pick up in store"
    And I continue to payment
    Then the payment page should be displayed
