
package com.aiqa.pages;

import com.aiqa.context.TestContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Locator;

public class HomePage {

    private final Page page;

    private final Locator mainHeading;

    public HomePage(TestContext context) {

        this.page = context.getPage();

        this.mainHeading = page.locator("h1").first();
    }

    public void navigateToHomePage(String url) {

        page.navigate(url);
    }

    public String getPageTitle() {

        return page.title();
    }

    public String getCurrentUrl() {

        return page.url();
    }

    public boolean isMainHeadingVisible() {

        return mainHeading.isVisible();
    }

    public String getMainHeadingText() {

        return mainHeading.textContent().trim();
    }
}
