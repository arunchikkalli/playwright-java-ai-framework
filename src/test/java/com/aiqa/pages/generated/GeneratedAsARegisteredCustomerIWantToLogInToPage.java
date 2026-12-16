package com.aiqa.pages.generated;

import com.aiqa.context.TestContext;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

/** Generated Playwright Page Object draft. Verify accessible names against the real DOM. */
public class GeneratedAsARegisteredCustomerIWantToLogInToPage {
    private final Page page;

    public GeneratedAsARegisteredCustomerIWantToLogInToPage(TestContext context) { this.page = context.getPage(); }

    public void openApplication() {
        String baseUrl = System.getProperty("generated.baseUrl", "").trim();
        if (baseUrl.isEmpty()) throw new IllegalStateException(
                "Set -Dgenerated.baseUrl=https://your-test-application before running generated tests.");
        page.navigate(baseUrl);
    }

    public void clickButton(String accessibleName) {
        Locator target = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(accessibleName));
        requireUnique(target, "button named '" + accessibleName + "'");
        target.click();
    }

    public void openLoginForm() {
        // Navigate directly to the sign-in page — the shop's "Sign in" link
        // on the product listing navigates to account creation, not the sign-in form.
        page.navigate("https://playwright-playground.com/shop/sign-in");
        page.locator("#sign-in-email").waitFor();
        page.locator("#sign-in-password").waitFor();
    }

    public void fillField(String accessibleName, String value) {
        Locator target;

        if ("Email".equals(accessibleName)) {
            target = page.locator("#sign-in-email");
        } else if ("Password".equals(accessibleName)) {
            target = page.locator("#sign-in-password");
        } else {
            target = page.getByLabel(accessibleName);
        }

        requireUnique(target, "field '" + accessibleName + "'");
        target.fill(value);
    }

    public void clickText(String text) {
        Locator target = page.getByText(text).first();
        target.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        target.click();
    }

    public void assertTextVisible(String expectedText) {
        Locator target = page.getByText(expectedText).first();
        target.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        if (!target.isVisible()) throw new AssertionError(
                "Expected visible text was not found: " + expectedText);
    }

    public void assertAuthenticationError() {
        page.waitForTimeout(1000);

        String bodyText = page.locator("body").innerText().toLowerCase();
        boolean textError = bodyText.contains("invalid")
                || bodyText.contains("incorrect")
                || bodyText.contains("wrong password")
                || bodyText.contains("failed")
                || bodyText.contains("try again")
                || bodyText.contains("unable to sign")
                || bodyText.contains("could not sign");

        Locator alert = page.locator(
                "[role='alert']:visible, "
                + "[aria-live='assertive']:visible, "
                + "[data-testid*='error' i]:visible");

        if (!textError && alert.count() == 0) {
            throw new AssertionError(
                    "Expected authentication error feedback after invalid login. "
                    + "Visible page text: " + bodyText);
        }
    }

    public void assertTextNotVisible(String text) {
        Locator target = page.getByText(text);
        int count = target.count();
        for (int index = 0; index < count; index++) {
            if (target.nth(index).isVisible()) {
                throw new AssertionError(
                        "Expected text not to be visible: " + text);
            }
        }
    }

    public void assertRequiredFieldInvalid(String accessibleName) {
        Locator target;

        if ("Email".equals(accessibleName)) {
            target = page.locator("#sign-in-email");
        } else if ("Password".equals(accessibleName)) {
            target = page.locator("#sign-in-password");
        } else {
            target = page.getByLabel(accessibleName);
        }

        requireUnique(target, "field '" + accessibleName + "'");

        boolean missing = Boolean.TRUE.equals(target.evaluate(
                "element => element.required && element.validity.valueMissing"));

        if (!missing) {
            throw new AssertionError(
                    "Expected required field '" + accessibleName
                            + "' to be invalid when empty.");
        }
    }

    public void pressEnterInField(String accessibleName) {
        Locator target = page.getByLabel(accessibleName);
        requireUnique(target, "field labelled '" + accessibleName + "'");
        target.press("Enter");
    }

    public void todo(String instruction) {
        throw new UnsupportedOperationException(
                "Generated draft requires application-specific implementation: " + instruction);
    }

    private void requireUnique(Locator locator, String description) {
        int count = locator.count();
        if (count != 1) throw new AssertionError(
                "Expected exactly one " + description + " but found " + count
                        + ". Inspect the DOM and update the generated locator.");
    }
}
