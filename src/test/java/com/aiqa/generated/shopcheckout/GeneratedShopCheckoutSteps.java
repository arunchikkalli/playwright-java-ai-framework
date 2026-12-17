package com.aiqa.generated.shopcheckout;

import com.aiqa.context.TestContext;
import com.aiqa.pages.generated.ShopCheckoutPage;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Map;

/**
 * Cucumber step definitions for the shop checkout flow.
 * Authentication is a critical checkpoint; later steps must not run unless
 * the shop confirms that the configured QA account is signed in.
 */
public class GeneratedShopCheckoutSteps {
    private final ShopCheckoutPage shop;
    private final Page page;

    public GeneratedShopCheckoutSteps(TestContext context) {
        this.shop = new ShopCheckoutPage(context);
        this.page = context.getPage();
    }

    @Given("I open the shop page")
    public void openShopPage() {
        shop.openShop();
    }

    @When("I sign in with the configured QA account")
    public void signInWithConfiguredQaAccount() {
        try {
            shop.signInFromEnvironment();
            verifyLoginSuccessful();
        } catch (AssertionError e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AssertionError(
                    "LOGIN FAILED: Unable to complete sign-in with the configured QA account. "
                            + "Check the credentials and login form. Cause: " + e.getMessage(),
                    e
            );
        }
    }

    /**
     * The shop displays an exact "Sign out" text control after successful
     * authentication. If it does not appear, fail this step immediately.
     */
    private void verifyLoginSuccessful() {
        Locator signOut = page.getByText(
                "Sign out",
                new Page.GetByTextOptions().setExact(true)
        );

        try {
            signOut.first().waitFor(
                    new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(10_000)
            );
            System.out.println(
                    "LOGIN SUCCESSFUL: authenticated 'Sign out' control is visible."
            );
        } catch (TimeoutError e) {
            String pageErrors;
            try {
                pageErrors = page.locator(
                        "[role='alert'], [aria-live='assertive']"
                ).allInnerTexts().toString();
            } catch (RuntimeException diagnosticError) {
                pageErrors = "Could not read login error messages: "
                        + diagnosticError.getMessage();
            }

            throw new AssertionError(
                    "LOGIN FAILED: Authentication was not confirmed within 10 seconds."
                            + System.lineSeparator()
                            + "Current URL: " + page.url()
                            + System.lineSeparator()
                            + "Visible login errors: " + pageErrors,
                    e
            );
        }
    }

    @When("I select the {string} category")
    public void selectCategory(String category) {
        shop.selectCategory(category);
    }

    @When("I add the product {string} from its product card to the cart")
    public void addNamedProductFromCard(String productName) {
        shop.addNamedProductToCart(productName);
    }

    @Then("the cart should contain {string}")
    public void cartShouldContainProduct(String productName) {
        shop.assertCartContainsProduct(productName);
    }

    @When("I search for product {string}")
    public void searchForProduct(String productName) {
        shop.searchProduct(productName);
    }

    @When("I add {string} to the cart")
    public void addProductToCart(String productName) {
        shop.addProductToCart(productName);
    }

    @When("I open the cart and proceed to checkout")
    public void openCartAndProceedToCheckout() {
        shop.openCartAndCheckout();
    }

    @When("I enter the delivery details:")
    public void enterDeliveryDetails(DataTable table) {
        Map<String, String> values = table.asMap(String.class, String.class);
        shop.enterDeliveryDetails(
                required(values, "fullName", "QA_SHOP_FULL_NAME"),
                required(values, "streetAddress", "QA_SHOP_STREET_ADDRESS"),
                required(values, "city", "QA_SHOP_CITY"),
                required(values, "postcode", "QA_SHOP_POSTCODE"),
                required(values, "country", "QA_SHOP_COUNTRY"));
    }

    @When("I select the delivery method {string}")
    public void selectDeliveryMethod(String method) {
        shop.selectDeliveryMethod(method);
    }

    @When("I continue to payment")
    public void continueToPayment() {
        shop.continueToPayment();
    }

    @Then("the payment page should be displayed")
    public void verifyPaymentPageDisplayed() {
        shop.assertPaymentPageDisplayed();
    }

    private static String required(Map<String, String> values, String key, String envName) {
        String value = values.get(key);
        if (value == null || value.isBlank() || value.startsWith("${")) {
            value = System.getenv(envName);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Set environment variable " + envName + " before running this draft.");
        }
        return value;
    }
}
