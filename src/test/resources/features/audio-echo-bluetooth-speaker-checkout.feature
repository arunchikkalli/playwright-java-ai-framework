@shop @checkout @audio
Feature: Audio category Echo Bluetooth Speaker checkout
  As a registered customer, I want to select the Echo Bluetooth Speaker from Audio,
  add it to my cart, choose store pickup, and reach the Payment page.

  Scenario: Buy-flow reaches Payment for Echo Bluetooth Speaker without placing an order
    Given I open the shop page
    When I sign in with the configured QA account
    And I select the "Audio" category
    And I add the product "Echo Bluetooth Speaker" from its product card to the cart
    And I open the cart and proceed to checkout
    Then the cart should contain "Echo Bluetooth Speaker"
    When I enter the delivery details:
      | fullName      | ${QA_SHOP_FULL_NAME}      |
      | streetAddress | ${QA_SHOP_STREET_ADDRESS} |
      | city          | ${QA_SHOP_CITY}           |
      | postcode      | ${QA_SHOP_POSTCODE}       |
      | country       | ${QA_SHOP_COUNTRY}        |
    And I select the delivery method "Pick up in store"
    And I continue to payment
    Then the payment page should be displayed
