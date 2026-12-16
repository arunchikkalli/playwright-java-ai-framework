# Review before executing: shop checkout draft

## Requirement represented
Open the shop, sign in, search for Aurora OLED TV, add it to cart, proceed through checkout, enter delivery details, select Pick up in store, continue to payment, and verify that the Payment page is displayed.

## Generated files
- `features/shop-checkout-payment.feature`
- `java/com/aiqa/generated/shopcheckout/GeneratedShopCheckoutSteps.java`
- `java/com/aiqa/pages/generated/ShopCheckoutPage.java`

## Configure credentials and test data
Do not place credentials in source files, feature files, shell history, or reports. Export test-only values in your terminal or CI secret store:

```bash
export QA_SHOP_EMAIL='your-test-account-email'
export QA_SHOP_PASSWORD='your-test-account-password'
export QA_SHOP_FULL_NAME='your test name'
export QA_SHOP_STREET_ADDRESS='your test street address'
export QA_SHOP_CITY='your test city'
export QA_SHOP_POSTCODE='your test postcode'
export QA_SHOP_COUNTRY='India'
```

## Required DOM review
The generated Page Object proposes accessible names: Sign in, Email, Password, Search products, Add to cart, Cart, Proceed to checkout, Full Name, Street Address, City, Postcode, Country, Pick up in store, Continue to payment, and Payment. Confirm the actual accessible names and whether the country control is a native select and the pickup choice is a labelled checkbox/radio. Scope Add to cart to the Aurora OLED TV product card if more than one such button exists. Adjust the checkout button label if the application uses a different name.

## Promote and run
After reviewing selectors and the application's test-data rules, copy the feature into `src/test/resources/features/`, the step class into `src/test/java/com/aiqa/generated/shopcheckout/`, and the Page Object into `src/test/java/com/aiqa/pages/generated/`. The Cucumber runner currently includes `com.aiqa.generated` glue. Then run `mvn clean test`.

This draft is not DOM-verified and has not been executed against the live website. The generated test stops at verifying the Payment page; it does not submit payment or place an order.
