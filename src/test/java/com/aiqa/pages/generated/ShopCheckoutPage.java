package com.aiqa.pages.generated;

import com.aiqa.context.TestContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

/**
 * Generated Playwright Page Object draft for the shop checkout requirement.
 * The role names and labels are proposed locators, not DOM-verified selectors.
 * Inspect the application and adjust them before promoting this class into src/test.
 */
public class ShopCheckoutPage {
    private static final String SHOP_URL     = "https://playwright-playground.com/shop";
    private static final String SIGN_IN_URL  = "https://playwright-playground.com/shop/sign-in";
    private final Page page;

    public ShopCheckoutPage(TestContext context) {
        this.page = context.getPage();
    }

    public void openShop() {
        page.navigate(SHOP_URL);
    }

    public void signInFromEnvironment() {
        String email    = requiredEnv("QA_SHOP_EMAIL");
        String password = requiredEnv("QA_SHOP_PASSWORD");

        // Navigate directly to the sign-in page — the shop's "Sign in" link
        // on the product listing navigates to account creation, not the sign-in form.
        page.navigate(SIGN_IN_URL);
        page.locator("#sign-in-email").waitFor();
        page.locator("#sign-in-email").fill(email);
        page.locator("#sign-in-password").fill(password);
        clickButton("Sign in");
    }

    public void searchProduct(String productName) {
        Locator search = page.getByRole(AriaRole.SEARCHBOX);
        if (search.count() != 1) {
            search = page.getByRole(AriaRole.TEXTBOX,
                    new Page.GetByRoleOptions().setName("Search products"));
        }
        requireOne(search, "product search field");
        search.fill(productName);
        search.press("Enter");
        page.getByText(productName, new Page.GetByTextOptions().setExact(true)).waitFor();
    }

    public void addProductToCart(String productName) {
        Locator product = page.getByText(
                productName,
                new Page.GetByTextOptions().setExact(true)
        );
        requireVisible(product, "product result '" + productName + "'");

        clickButton("Add to cart");

        // Give the shop UI time to update the cart.
        page.waitForTimeout(1000);

        String cartText = page.locator("a:visible")
                .allTextContents()
                .stream()
                .filter(text -> text.contains("Cart"))
                .findFirst()
                .orElse("Cart link not found");

        System.out.println("\n========== ADD TO CART DIAGNOSTICS ==========");
        System.out.println("Current URL: " + page.url());
        System.out.println("Cart link: " + cartText);
        System.out.println("Visible buttons: "
                + page.locator("button:visible").allTextContents());
        System.out.println("Visible alerts: "
                + page.locator("[role='alert']:visible").allTextContents());
        System.out.println("Page text: "
                + page.locator("body").innerText());
        System.out.println("========== END ADD TO CART DIAGNOSTICS ==========");

        if (cartText.matches("(?s).*Cart\\s*\\(0\\).*")) {
            throw new AssertionError(
                    "Add to cart was clicked, but the cart still shows zero items. "
                            + "Inspect the diagnostics to identify why the item was not added."
            );
        }
    }

    public void openCartAndCheckout() {
        // Find the cart link dynamically, including its item count: Cart (1).
        Locator links = page.locator("a:visible");
        boolean cartClicked = false;

        for (int i = 0; i < links.count(); i++) {
            Locator link = links.nth(i);
            String linkText = link.innerText().trim();

            if (linkText.matches("Cart\\s*\\(\\d+\\)")) {
                System.out.println("Clicking cart link: " + linkText);
                link.click();
                cartClicked = true;
                break;
            }
        }

        if (!cartClicked) {
            throw new AssertionError(
                    "Could not find a visible Cart link with an item count."
            );
        }

        page.waitForTimeout(1000);

        System.out.println("\n========== CART PAGE DIAGNOSTICS ==========");
        System.out.println("Current URL: " + page.url());
        System.out.println("Visible buttons: "
                + page.locator("button:visible").allTextContents());
        System.out.println("Visible links: "
                + page.locator("a:visible").allTextContents());
        System.out.println("Visible headings: "
                + page.locator("h1:visible, h2:visible, h3:visible")
                .allTextContents());
        System.out.println("Page text: " + page.locator("body").innerText());
        System.out.println("========== END CART PAGE DIAGNOSTICS ==========");

        Locator checkoutActions = page.locator(
                "button:visible, a:visible"
        ).filter(
                new Locator.FilterOptions().setHasText("checkout")
        );

        if (checkoutActions.count() != 1) {
            throw new AssertionError(
                    "Cart opened, but expected one checkout action. Found: "
                            + checkoutActions.count()
                            + ". Inspect the cart page diagnostics."
            );
        }

        checkoutActions.click();
    }

    public void enterDeliveryDetails(String fullName, String streetAddress,
                                     String city, String postcode, String country) {

        System.out.println("\n========== CHECKOUT FORM DIAGNOSTICS ==========");
        System.out.println("Current URL: " + page.url());

        Locator fields = page.locator(
                "input:visible, textarea:visible, select:visible"
        );

        System.out.println("Visible field count: " + fields.count());

        for (int i = 0; i < fields.count(); i++) {
            Locator field = fields.nth(i);

            System.out.println(
                    "Field " + i
                            + " | tag=" + field.evaluate("el => el.tagName")
                            + " | type=" + field.getAttribute("type")
                            + " | id=" + field.getAttribute("id")
                            + " | name=" + field.getAttribute("name")
                            + " | placeholder=" + field.getAttribute("placeholder")
                            + " | aria-label=" + field.getAttribute("aria-label")
                            + " | autocomplete=" + field.getAttribute("autocomplete")
            );
        }

        System.out.println("Visible labels: "
                + page.locator("label:visible").allTextContents());

        System.out.println("Visible buttons: "
                + page.locator("button:visible").allTextContents());

        System.out.println("Visible headings: "
                + page.locator("h1:visible, h2:visible, h3:visible")
                .allTextContents());

        System.out.println("========== END CHECKOUT FORM DIAGNOSTICS ==========");

        fillLabel("Full Name", fullName);
        fillLabel("Street Address", streetAddress);
        fillLabel("City", city);
        fillLabel("Postcode", postcode);

        Locator countryField = page.getByLabel("Country");
        requireOne(countryField, "Country field");
        countryField.selectOption(new SelectOption().setLabel(country));
    }

    public void selectDeliveryMethod(String method) {
        Locator option = page.getByLabel(method);
        requireOne(option, "delivery method '" + method + "'");
        option.check();
    }

    public void continueToPayment() {
        clickButton("Continue to payment");
    }

    public void assertPaymentPageDisplayed() {
        Locator heading = page.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Payment"));
        requireVisible(heading, "Payment page heading");
    }

    private void fillLabel(String label, String value) {
        Locator field = page.getByLabel(label);
        requireOne(field, "field labelled '" + label + "'");
        field.fill(value);
    }

    private void clickButton(String name) {
        Locator button = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(name));
        requireOne(button, "button named '" + name + "'");
        button.click();
    }

    private void clickButtonOrLink(String name) {
        Locator button = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(name));
        if (button.count() == 1) {
            button.click();
            return;
        }
        Locator link = page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName(name));
        requireOne(link, "button or link named '" + name + "'");
        link.click();
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set environment variable " + name + " before running the test.");
        }
        return value;
    }

    private static void requireOne(Locator locator, String description) {
        int count = locator.count();
        if (count != 1) {
            throw new AssertionError("Expected exactly one " + description + " but found " + count
                    + ". Inspect the DOM and update the generated locator.");
        }
    }

    private static void requireVisible(Locator locator, String description) {
        if (locator.count() < 1 || !locator.first().isVisible()) {
            throw new AssertionError("Expected visible " + description + " but it was not found.");
        }
    }
}
