package com.aiqa.pages.generated;


import com.aiqa.context.TestContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;

/**
 * Playwright Page Object for the QA Playground shop checkout flows.
 * Audio category and Echo product-card selectors are grounded in the captured
 * DOM evidence. Checkout form labels were confirmed during manual exploration.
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

        // Wait for the asynchronous shop listing to finish loading.
        page.locator("li.shop-card").first().waitFor(
                new Locator.WaitForOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE)
                        .setTimeout(20_000)
        );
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


    /** Selects the Audio category using the category link observed in the DOM inspection. */
    /** Selects a category after the shop listing has loaded. */
    public void selectCategory(String category) {

        // Ensure the shop content is available before locating category controls.
        page.locator("li.shop-card").first().waitFor(
                new Locator.WaitForOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE)
                        .setTimeout(20_000)
        );

        Locator link = category.equalsIgnoreCase("Audio")
                ? page.locator("a[href*='category=audio']")
                : page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName(category).setExact(true));

        requireOne(link, "category link '" + category + "'");
        link.click();

        // Wait for the filtered product list to render.
        page.locator("li.shop-card").first().waitFor(
                new Locator.WaitForOptions()
                        .setState(com.microsoft.playwright.options.WaitForSelectorState.VISIBLE)
                        .setTimeout(20_000)
        );
    }

    /** Adds the named product from its own product card, avoiding another card's button. */
    public void addNamedProductToCart(String productName) {
        Locator card = page.locator("li.shop-card").filter(
                new Locator.FilterOptions().setHasText(productName));
        page.getByText(productName,
                new Page.GetByTextOptions().setExact(true)).waitFor(
                new Locator.WaitForOptions().setTimeout(15_000));
        requireOne(card, "product card for '" + productName + "'");
        Locator name = card.getByText(productName,
                new Locator.GetByTextOptions().setExact(true));
        requireVisible(name, "product '" + productName + "'");
        Locator add = card.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Add to cart").setExact(true));
        requireOne(add, "Add to cart button for '" + productName + "'");
        add.click();
        Locator cart = page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName(java.util.regex.Pattern.compile("Cart\\s*\\(\\d+\\)")));
        cart.waitFor(new Locator.WaitForOptions().setTimeout(10_000));
        String cartLabel = cart.innerText().trim();
        if (cartLabel.matches("(?s).*Cart\\s*\\(0\\).*")) {
            throw new AssertionError("Cart count did not increase after adding " + productName);
        }
    }

    public void assertCartContainsProduct(String productName) {
        System.out.println("\n========== CHECKOUT PAGE DIAGNOSTICS ==========");
        System.out.println("Current URL: " + page.url());
        System.out.println("Page text:\n" + page.locator("body").innerText());

        Locator exactText = page.getByText(
                productName,
                new Page.GetByTextOptions().setExact(true)
        );

        Locator partialText = page.getByText(
                productName,
                new Page.GetByTextOptions().setExact(false)
        );

        System.out.println("Exact text matches: " + exactText.count());
        System.out.println("Partial text matches: " + partialText.count());

        System.out.println("========== END CHECKOUT DIAGNOSTICS ==========");

        requireVisible(partialText, "checkout summary product '" + productName + "'");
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
