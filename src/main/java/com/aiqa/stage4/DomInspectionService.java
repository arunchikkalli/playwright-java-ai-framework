
package com.aiqa.stage4;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import com.microsoft.playwright.options.WaitForSelectorState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.options.AriaRole;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Captures observable DOM evidence and accessible locator candidates.
 * This service is read-only: it does not click, fill, submit or modify the page.
 */
public final class DomInspectionService {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final String LOADING_TEXT = "Loading products…";
    private static final String AUDIO_CATEGORY = "Audio";
    private static final String TARGET_PRODUCT = "Echo Bluetooth Speaker";
    private static final int NAVIGATION_TIMEOUT_MS = 45_000;
    private static final int ELEMENT_TIMEOUT_MS = 15_000;
    private static final int CATALOGUE_TIMEOUT_MS = 30_000;

    public InspectionResult inspect(
            String url,
            Path outputDir,
            boolean headless
    ) throws Exception {

        Files.createDirectories(outputDir);

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions().setHeadless(headless)
            );

            try {
                Page page = browser.newPage();

                page.navigate(
                        url,
                        new Page.NavigateOptions()
                                .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                                .setTimeout(NAVIGATION_TIMEOUT_MS)
                );

                page.locator("body").waitFor(
                        new Locator.WaitForOptions()
                                .setTimeout(ELEMENT_TIMEOUT_MS)
                );

                /*
                 * The shop loads products asynchronously.
                 * Wait for its visible loading message to disappear.
                 */
                String initialText = page.locator("body").innerText(
                        new Locator.InnerTextOptions()
                                .setTimeout(ELEMENT_TIMEOUT_MS)
                );

                boolean loadingIndicatorFound =
                        initialText.contains(LOADING_TEXT);

                boolean catalogueReady = true;
                String readinessMessage;

                if (loadingIndicatorFound) {
                    try {
                        page.getByText(
                                LOADING_TEXT,
                                new Page.GetByTextOptions().setExact(true)
                        ).waitFor(
                                new Locator.WaitForOptions()
                                        .setState(WaitForSelectorState.HIDDEN)
                                        .setTimeout(CATALOGUE_TIMEOUT_MS)
                        );

                        catalogueReady = true;
                        readinessMessage =
                                "Product loading indicator disappeared.";

                    } catch (PlaywrightException e) {
                        catalogueReady = false;
                        readinessMessage =
                                "Timed out waiting for the product loading indicator to disappear: "
                                        + e.getMessage();
                    }
                } else {
                    readinessMessage =
                            "Loading indicator was not present in the initial page snapshot.";
                }

                /*
                 * Capture the page only after the loading wait.
                 * If the wait times out, preserve the evidence and report
                 * that the catalogue readiness could not be confirmed.
                 */
                String title = page.title();
                String finalSnapshot = page.locator("body").innerText(
                        new Locator.InnerTextOptions()
                                .setTimeout(ELEMENT_TIMEOUT_MS)
                );

                if (finalSnapshot.contains(LOADING_TEXT)) {
                    catalogueReady = false;
                    readinessMessage =
                            "The product loading indicator is still visible in the final snapshot.";
                }

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> elements =
                        (List<Map<String, Object>>) (List<?>)
                                page.locator(
                                        "input,button,a,select,textarea," +
                                                "[role='button'],[role='link']"
                                ).evaluateAll(
                                        "(els) => els.map((e) => ({" +
                                                "tag:e.tagName.toLowerCase()," +
                                                "type:e.getAttribute('type')," +
                                                "text:(e.innerText||e.value||'').trim()," +
                                                "ariaLabel:e.getAttribute('aria-label')," +
                                                "placeholder:e.getAttribute('placeholder')," +
                                                "name:e.getAttribute('name')," +
                                                "id:e.id," +
                                                "role:e.getAttribute('role')," +
                                                "disabled:!!e.disabled," +
                                                "labels:e.labels ? Array.from(e.labels).map(l=>l.innerText.trim()) : []" +
                                                "}))"
                                );

                Map<String, Object> evidence = new LinkedHashMap<>();
                evidence.put("url", page.url());
                evidence.put("title", title);
                evidence.put("capturedAt", Instant.now().toString());
                evidence.put("loadingIndicatorFound", loadingIndicatorFound);
                evidence.put("catalogueReady", catalogueReady);
                evidence.put("readinessMessage", readinessMessage);
                evidence.put("elements", elements);

                Files.writeString(
                        outputDir.resolve("dom-snapshot.txt"),
                        finalSnapshot,
                        StandardCharsets.UTF_8
                );

                JSON.writerWithDefaultPrettyPrinter().writeValue(
                        outputDir.resolve("dom-elements.json").toFile(),
                        evidence
                );

                StringBuilder md = new StringBuilder("# DOM locator evidence\n\n")
                        .append("- URL: ").append(page.url())
                        .append("\n- Title: ").append(title)
                        .append("\n- Interactive elements: ").append(elements.size())
                        .append("\n- Loading indicator found: ").append(loadingIndicatorFound)
                        .append("\n- Catalogue ready: ").append(catalogueReady)
                        .append("\n- Readiness: ").append(clean(readinessMessage))
                        .append("\n\n")
                        .append("| Element | Accessible evidence | State |")
                        .append("\n|---|---|---|\n");

                for (Map<String, Object> element : elements) {
                    String label = first(
                            element.get("ariaLabel"),
                            element.get("text"),
                            element.get("placeholder"),
                            element.get("labels"),
                            element.get("name"),
                            element.get("id")
                    );

                    md.append("| ")
                            .append(element.get("tag"))
                            .append(" | ")
                            .append(clean(label))
                            .append(" | ")
                            .append(Boolean.TRUE.equals(element.get("disabled"))
                                    ? "disabled" : "enabled")
                            .append(" |\n");
                }

                Files.writeString(
                        outputDir.resolve("locator-evidence.md"),
                        md.toString(),
                        StandardCharsets.UTF_8
                );
                Map<String, Object> audioEvidence;

                try {
                    audioEvidence = inspectAudioCategory(
                            page,
                            outputDir.resolve("audio")
                    );
                } catch (Exception e) {
                    audioEvidence = new LinkedHashMap<>();
                    audioEvidence.put("status", "FAILED");
                    audioEvidence.put("error", e.getMessage());
                }

                JSON.writerWithDefaultPrettyPrinter().writeValue(
                        outputDir.resolve("audio-inspection-summary.json").toFile(),
                        audioEvidence
                );
                return new InspectionResult(
                        page.url(),
                        title,
                        elements.size(),
                        loadingIndicatorFound,
                        catalogueReady,
                        readinessMessage
                );

            } finally {
                browser.close();
            }
        }
    }

    private static String first(Object... values) {
        for (Object value : values) {
            if (value != null
                    && !value.toString().isBlank()
                    && !value.toString().equals("[]")) {
                return value.toString();
            }
        }
        return "";
    }

    private static String clean(Object value) {
        return String.valueOf(value)
                .replace("|", "\\|")
                .replace("\n", " ")
                .replace("\r", " ");
    }

    public record InspectionResult(
            String url,
            String title,
            int interactiveElementCount,
            boolean loadingIndicatorFound,
            boolean catalogueReady,
            String readinessMessage
    ) {}
    private Map<String, Object> inspectAudioCategory(
            Page page,
            Path outputDir
    ) throws Exception {

        Files.createDirectories(outputDir);

        // Navigate to Audio category.
        page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions()
                        .setName(AUDIO_CATEGORY)
                        .setExact(true)
        ).click();

        // Wait until the Audio category has finished rendering its products.
        page.getByText(
                "3 products",
                new Page.GetByTextOptions().setExact(true)
        ).waitFor(
                new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(CATALOGUE_TIMEOUT_MS)
        );

// Wait for the target product to become visible.
        Locator targetProduct = page.getByText(
                TARGET_PRODUCT,
                new Page.GetByTextOptions().setExact(true)
        );

        targetProduct.waitFor(
                new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(CATALOGUE_TIMEOUT_MS)
        );

        // Wait for the category page to finish loading.
        boolean loadingFound = page.getByText(
                LOADING_TEXT,
                new Page.GetByTextOptions().setExact(true)
        ).isVisible();

        boolean ready = true;
        String readiness;

        if (loadingFound) {
            try {
                page.getByText(
                        LOADING_TEXT,
                        new Page.GetByTextOptions().setExact(true)
                ).waitFor(
                        new Locator.WaitForOptions()
                                .setState(WaitForSelectorState.HIDDEN)
                                .setTimeout(CATALOGUE_TIMEOUT_MS)
                );

                readiness = "Audio product loading indicator disappeared.";

            } catch (PlaywrightException e) {
                ready = false;
                readiness = "Timed out waiting for Audio products: "
                        + e.getMessage();
            }
        } else {
            readiness = "No loading indicator found on Audio category.";
        }

        String snapshot = page.locator("body").innerText();

        if (snapshot.contains(LOADING_TEXT)) {
            ready = false;
            readiness = "Audio loading indicator remains visible.";
        }

        // Look for the exact requested product.
        Locator product = page.getByText(
                TARGET_PRODUCT,
                new Page.GetByTextOptions().setExact(true)
        );

        boolean productFound = product.count() > 0;

        boolean addToCartFound = false;
        String productContainer = "";

        if (productFound) {
            // Inspect the nearest product-card-like ancestor.
            productContainer = (String) product.evaluate(
                    """
                    element => {
                        let current = element;
                        for (let i = 0; i < 6 && current; i++) {
                            if (
                                current.querySelector &&
                                current.querySelector(
                                    'button, a[href]'
                                )
                            ) {
                                return current.outerHTML;
                            }
                            current = current.parentElement;
                        }
                        return element.parentElement?.outerHTML || '';
                    }
                    """
            );

            addToCartFound = (boolean) product.evaluate(
                    """
                    element => {
                        let current = element;
                        for (let i = 0; i < 6 && current; i++) {
                            if (current.querySelectorAll) {
                                const buttons = [
                                    ...current.querySelectorAll('button')
                                ];
                                if (buttons.some(
                                    b => b.innerText.trim() === 'Add to cart'
                                )) {
                                    return true;
                                }
                            }
                            current = current.parentElement;
                        }
                        return false;
                    }
                    """
            );
        }

        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("url", page.url());
        evidence.put("title", page.title());
        evidence.put("capturedAt", Instant.now().toString());
        evidence.put("loadingIndicatorFound", loadingFound);
        evidence.put("catalogueReady", ready);
        evidence.put("readinessMessage", readiness);
        evidence.put("targetProduct", TARGET_PRODUCT);
        evidence.put("productFound", productFound);
        evidence.put("productAddToCartFound", addToCartFound);
        evidence.put("productContainerHtml", productContainer);
        evidence.put("snapshot", snapshot);

        JSON.writerWithDefaultPrettyPrinter().writeValue(
                outputDir.resolve("audio-inspection.json").toFile(),
                evidence
        );

        Files.writeString(
                outputDir.resolve("audio-snapshot.txt"),
                snapshot,
                StandardCharsets.UTF_8
        );

        return evidence;
    }
}
