
package com.aiqa.steps;

import com.aiqa.config.ConfigManager;
import com.aiqa.context.TestContext;
import com.aiqa.pages.HomePage;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

import org.junit.jupiter.api.Assertions;

public class HomePageSteps {

    private final HomePage homePage;

    public HomePageSteps(TestContext context) {

        this.homePage = new HomePage(context);
    }

    @Given("I open the QA Playground homepage")
    public void openHomePage() {

        homePage.navigateToHomePage(
                ConfigManager.getHomepageUrl()
        );
    }

    @When("the homepage has loaded")
    public void verifyHomePageLoaded() {

        Assertions.assertTrue(
                homePage.isMainHeadingVisible(),
                "Homepage heading is not visible"
        );
    }

    @Then("the browser title should contain {string}")
    public void verifyBrowserTitle(String expectedTitle) {

        String actualTitle = homePage.getPageTitle();

        Assertions.assertTrue(
                actualTitle.contains(expectedTitle),
                "Expected title: " + expectedTitle
                        + ", Actual title: " + actualTitle
        );
    }

    @Then("the current URL should contain {string}")
    public void verifyCurrentUrl(String expectedUrl) {

        Assertions.assertTrue(
                homePage.getCurrentUrl().contains(expectedUrl),
                "Expected URL to contain: " + expectedUrl
        );
    }

    @Then("the main heading should be visible")
    public void verifyMainHeading() {

        Assertions.assertTrue(
                homePage.isMainHeadingVisible(),
                "Main heading is not visible"
        );

        System.out.println(
                "Homepage heading: " +
                        homePage.getMainHeadingText()
        );
    }
}
