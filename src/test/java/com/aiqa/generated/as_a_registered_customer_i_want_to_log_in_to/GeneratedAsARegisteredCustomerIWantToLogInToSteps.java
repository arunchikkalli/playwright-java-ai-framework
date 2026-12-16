package com.aiqa.generated.as_a_registered_customer_i_want_to_log_in_to;

import com.aiqa.context.TestContext;
import com.aiqa.pages.generated.GeneratedAsARegisteredCustomerIWantToLogInToPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

/** Generated draft. Review selectors, test data, and expected messages before execution. */
public class GeneratedAsARegisteredCustomerIWantToLogInToSteps {
    private final GeneratedAsARegisteredCustomerIWantToLogInToPage page;

    public GeneratedAsARegisteredCustomerIWantToLogInToSteps(TestContext context) {
        this.page = new GeneratedAsARegisteredCustomerIWantToLogInToPage(context);
    }

    @Given("I am on the application")
    public void generatedStep1() {
        page.openApplication();
    }

    @When("I submit valid login credentials")
    public void generatedStep2() {
        page.openLoginForm(); page.fillField("Email", System.getenv().getOrDefault("QA_SHOP_EMAIL", "")); page.fillField("Password", System.getenv().getOrDefault("QA_SHOP_PASSWORD", "")); page.clickButton("Sign in");
    }

    @Then("the account dashboard should be visible")
    public void generatedStep3() {
        page.assertTextVisible("Sign out");
    }

    @When("I submit invalid login credentials")
    public void generatedStep4() {
        page.openLoginForm(); page.fillField("Email", System.getenv().getOrDefault("QA_SHOP_EMAIL", "")); page.fillField("Password", System.getenv().getOrDefault("QA_SHOP_INVALID_PASSWORD", "InvalidPasswordForNegativeTest!")); page.clickButton("Sign in");
    }

    @Then("an authentication error should be visible")
    public void generatedStep5() {
        page.assertAuthenticationError();
    }

    @When("I submit login with an empty email and a valid password")
    public void generatedStep6() {
        page.openLoginForm(); page.fillField("Email", ""); page.fillField("Password", System.getenv().getOrDefault("QA_SHOP_PASSWORD", "")); page.clickButton("Sign in");
    }

    @Then("the login form should reject the missing email")
    public void generatedStep7() {
        page.assertRequiredFieldInvalid("Email");
    }

    @When("I submit login with a valid email and an empty password")
    public void generatedStep8() {
        page.openLoginForm(); page.fillField("Email", System.getenv().getOrDefault("QA_SHOP_EMAIL", "")); page.fillField("Password", ""); page.clickButton("Sign in");
    }

    @Then("the login form should reject the missing password")
    public void generatedStep9() {
        page.assertRequiredFieldInvalid("Password");
    }

    @Given("I am signed in to the application")
    public void generatedStep10() {
        page.openApplication(); page.openLoginForm(); page.fillField("Email", System.getenv().getOrDefault("QA_SHOP_EMAIL", "")); page.fillField("Password", System.getenv().getOrDefault("QA_SHOP_PASSWORD", "")); page.clickButton("Sign in");
    }

    @When("I sign out of the account")
    public void generatedStep11() {
        page.clickText("Sign out");
    }

    @Then("I should see the sign-in option")
    public void generatedStep12() {
        page.assertTextVisible("Sign in"); page.assertTextNotVisible("Sign out");
    }

}
