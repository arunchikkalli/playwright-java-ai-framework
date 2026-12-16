
package com.aiqa.context;

import com.aiqa.config.ConfigManager;
import com.microsoft.playwright.*;

public class TestContext {

    private Playwright playwright;
    private Browser browser;
    private BrowserContext browserContext;
    private Page page;

    public void initializeBrowser() {

        playwright = Playwright.create();

        String browserName = ConfigManager.getBrowser();

        BrowserType.LaunchOptions options =
                new BrowserType.LaunchOptions()
                        .setHeadless(ConfigManager.isHeadless())
                        .setSlowMo(ConfigManager.getSlowMo());

        switch (browserName.toLowerCase()) {

            case "firefox":
                browser = playwright.firefox().launch(options);
                break;

            case "webkit":
                browser = playwright.webkit().launch(options);
                break;

            default:
                browser = playwright.chromium().launch(options);
                break;
        }

        browserContext = browser.newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1440, 900)
        );

        page = browserContext.newPage();

        System.out.println("Browser initialized: " + browserName);
    }

    public Playwright getPlaywright() {
        return playwright;
    }

    public Browser getBrowser() {
        return browser;
    }

    public BrowserContext getBrowserContext() {
        return browserContext;
    }

    public Page getPage() {
        return page;
    }

    public void closeBrowser() {

        if (browserContext != null) {
            browserContext.close();
        }

        if (browser != null) {
            browser.close();
        }

        if (playwright != null) {
            playwright.close();
        }

        System.out.println("Browser closed successfully");
    }
}
