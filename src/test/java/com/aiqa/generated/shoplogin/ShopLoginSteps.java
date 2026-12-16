package com.aiqa.generated.shoplogin;

import com.aiqa.context.TestContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/**
 * Positive and negative login coverage for the same Playwright Playground shop
 * used by the checkout scenario. Credentials are read only from environment.
 */
public class ShopLoginSteps {
    private final Page page;

    public ShopLoginSteps(TestContext context) {
        this.page = context.getPage();
    }

    @Given("I am on the shop login page")
    public void openShopLoginPage() {
        // Navigate directly — the shop's "Sign in" link navigates to account
        // creation, not the sign-in form.
        page.navigate("https://playwright-playground.com/shop/sign-in");
        requireVisible(page.locator("#sign-in-email"), "sign-in email field");
        requireVisible(page.locator("#sign-in-password"), "sign-in password field");
    }

    @When("I log in with valid credentials")
    public void loginWithValidCredentials() {
        submitLogin(requiredEnv("QA_SHOP_EMAIL"), requiredEnv("QA_SHOP_PASSWORD"));
    }

    @When("I log in with invalid credentials")
    public void loginWithInvalidCredentials() {
        String email = requiredEnv("QA_SHOP_EMAIL");
        String invalidPassword = System.getenv("QA_SHOP_INVALID_PASSWORD");
        if (invalidPassword == null || invalidPassword.isBlank()) {
            invalidPassword = "InvalidPasswordForNegativeTest!";
        }
        submitLogin(email, invalidPassword);
    }

    @Then("I should be successfully authenticated")
    public void verifySuccessfulAuthentication() {
        Locator signOut = page.getByText(
                "Sign out", new Page.GetByTextOptions().setExact(true));
        try {
            signOut.first().waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(10_000));
        } catch (TimeoutError e) {
            throw new AssertionError(
                    "Login was not confirmed: expected the exact 'Sign out' control. "
                            + "Current URL: " + page.url()
                            + ". Visible page text: " + safeBodyText(), e);
        }
        System.out.println("LOGIN POSITIVE TEST PASSED: 'Sign out' is visible.");
    }

    @Then("I should see a login error")
    public void verifyLoginError() {
        // Allow the shop's client-side authentication response/toast to render.
        page.waitForTimeout(1_000);
        String body = safeBodyText();
        String normalized = body.toLowerCase();

        boolean errorTextPresent =
                normalized.contains("invalid")
                || normalized.contains("incorrect")
                || normalized.contains("wrong password")
                || normalized.contains("failed")
                || normalized.contains("try again")
                || normalized.contains("unable to sign")
                || normalized.contains("could not sign");

        Locator alert = page.locator(
                "[role='alert']:visible, [aria-live='assertive']:visible, "
                + "[data-testid*='error' i]:visible");

        if (!errorTextPresent && alert.count() == 0) {
            throw new AssertionError(
                    "Invalid login did not expose a recognizable error message or alert. "
                            + "Inspect the actual shop error wording/DOM and update this assertion. "
                            + "Visible page text: " + body);
        }

        System.out.println("LOGIN NEGATIVE TEST: error feedback detected.");
    }

    @Then("I should not be authenticated")
    public void verifyNotAuthenticated() {
        Locator signOut = page.getByText(
                "Sign out", new Page.GetByTextOptions().setExact(true));
        if (signOut.count() > 0 && signOut.first().isVisible()) {
            throw new AssertionError(
                    "Invalid credentials unexpectedly authenticated the user.");
        }
        System.out.println("LOGIN NEGATIVE TEST PASSED: authenticated control is absent.");
    }

    private void submitLogin(String email, String password) {
        Locator emailField = page.locator("#sign-in-email");
        Locator passwordField = page.locator("#sign-in-password");
        requireVisible(emailField, "sign-in email field");
        requireVisible(passwordField, "sign-in password field");

        emailField.fill(email);
        passwordField.fill(password);

        Locator submit = page.getByRole(
                com.microsoft.playwright.options.AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Sign in"));
        if (submit.count() != 1) {
            throw new AssertionError(
                    "Expected exactly one Sign in button but found " + submit.count());
        }
        submit.click();
    }

    private void clickSignInEntry() {
        Locator button = page.getByRole(
                com.microsoft.playwright.options.AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Sign in"));
        if (button.count() == 1) {
            button.click();
            return;
        }

        Locator link = page.getByRole(
                com.microsoft.playwright.options.AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Sign in"));
        if (link.count() == 1) {
            link.click();
            return;
        }

        throw new AssertionError(
                "Could not find exactly one Sign in button or link on the shop page. "
                        + "Buttons: " + page.locator("button:visible").allTextContents()
                        + "; links: " + page.locator("a:visible").allTextContents());
    }

    private static void requireVisible(Locator locator, String description) {
        if (locator.count() != 1 || !locator.first().isVisible()) {
            throw new AssertionError("Expected exactly one visible " + description
                    + " but found " + locator.count());
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Set environment variable " + name + " before running login tests.");
        }
        return value;
    }

    private String safeBodyText() {
        try {
            return page.locator("body").innerText();
        } catch (RuntimeException e) {
            return "<page text unavailable: " + e.getMessage() + ">";
        }
    }
}
