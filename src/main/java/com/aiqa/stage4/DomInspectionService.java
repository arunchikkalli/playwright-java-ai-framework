package com.aiqa.stage4;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Captures observable DOM evidence and accessible locator candidates; it never changes the page. */
public final class DomInspectionService {
    private static final ObjectMapper JSON = new ObjectMapper();

    public InspectionResult inspect(String url, Path outputDir, boolean headless) throws Exception {
        Files.createDirectories(outputDir);
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions().setHeadless(headless));
            try {
                Page page = browser.newPage();
                page.navigate(url, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                    .setTimeout(45000));
                page.locator("body").waitFor(new Locator.WaitForOptions().setTimeout(15000));
                String title = page.title();
                String snapshot = page.locator("body").innerText(
                    new Locator.InnerTextOptions().setTimeout(15000));
                @SuppressWarnings("unchecked")
                List<Map<String,Object>> elements = (List<Map<String,Object>>) (List<?>)
                    page.locator("input,button,a,select,textarea,[role='button'],[role='link']")
                    .evaluateAll("(els) => els.map((e) => ({tag:e.tagName.toLowerCase(), type:e.getAttribute('type'), " +
                        "text:(e.innerText||e.value||'').trim(), ariaLabel:e.getAttribute('aria-label'), " +
                        "placeholder:e.getAttribute('placeholder'), name:e.getAttribute('name'), " +
                        "id:e.id, role:e.getAttribute('role'), disabled:!!e.disabled, " +
                        "labels:e.labels ? Array.from(e.labels).map(l=>l.innerText.trim()) : []}))");
                Map<String,Object> evidence = new LinkedHashMap<>();
                evidence.put("url", page.url()); evidence.put("title", title);
                evidence.put("capturedAt", java.time.Instant.now().toString());
                evidence.put("elements", elements);
                Files.writeString(outputDir.resolve("dom-snapshot.txt"), snapshot, StandardCharsets.UTF_8);
                JSON.writerWithDefaultPrettyPrinter().writeValue(outputDir.resolve("dom-elements.json").toFile(), evidence);
                StringBuilder md = new StringBuilder("# DOM locator evidence\n\n")
                    .append("- URL: ").append(page.url()).append("\n- Title: ").append(title)
                    .append("\n- Interactive elements: ").append(elements.size()).append("\n\n")
                    .append("| Element | Accessible evidence | State |\n|---|---|---|\n");
                for (Map<String,Object> e : elements) {
                    String label = first(e.get("ariaLabel"), e.get("text"), e.get("placeholder"),
                        e.get("labels"), e.get("name"), e.get("id"));
                    md.append("| ").append(e.get("tag")).append(" | ").append(clean(label))
                       .append(" | ").append(Boolean.TRUE.equals(e.get("disabled")) ? "disabled" : "enabled")
                       .append(" |\n");
                }
                Files.writeString(outputDir.resolve("locator-evidence.md"), md.toString(), StandardCharsets.UTF_8);
                return new InspectionResult(page.url(), title, elements.size());
            } finally { browser.close(); }
        }
    }
    private static String first(Object... values) {
        for (Object v : values) {
            if (v != null && !v.toString().isBlank() && !v.toString().equals("[]")) {
                return v.toString();
            }
        }
        return "";
    }
    private static String clean(Object value) {
        return String.valueOf(value).replace("|","\\|").replace("\n"," ").replace("\r"," ");
    }
    public record InspectionResult(String url, String title, int interactiveElementCount) {}
}
