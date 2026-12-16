package com.aiqa.ai.agents;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Deterministic, dependency-free QA heuristics. This is deliberately not an LLM:
 * it uses transparent Java rules and reports the evidence/rules that matched.
 */
public final class LocalAgentEngine {
    private static final Map<String, List<String>> REGRESSION_AREAS = Map.ofEntries(
        Map.entry("checkout", List.of("cart", "checkout", "payment", "order confirmation", "guest checkout", "saved address")),
        Map.entry("payment", List.of("payment", "card", "billing", "refund", "transaction", "validation")),
        Map.entry("authentication", List.of("login", "sign in", "logout", "password", "session", "authentication")),
        Map.entry("search", List.of("search", "filter", "sort", "catalog", "product listing")),
        Map.entry("account", List.of("profile", "address", "account", "preferences")),
        Map.entry("navigation", List.of("navigation", "menu", "header", "footer", "routing", "url"))
    );

    private LocalAgentEngine() {}

    public static AgentResult analyze(String agent, String input) {
        String text = input == null ? "" : input.trim();
        String lower = text.toLowerCase(Locale.ROOT);
        String details = switch (agent) {
            case "TestPlannerAgent" -> plan(text, lower);
            case "TestCaseGeneratorAgent" -> generateCases(text, lower);
            case "TestDataAgent" -> testData(text, lower);
            case "RegressionAnalysisAgent" -> regression(lower);
            case "TestExecutionAgent" -> execution(lower);
            case "LocatorIntelligenceAgent" -> locators(lower);
            case "SelfHealingAgent" -> selfHealing(lower);
            case "FailureAnalysisAgent" -> failure(lower);
            case "RootCauseAgent" -> rootCause(lower);
            case "CodeReviewAgent" -> codeReview(text, lower);
            case "ReportingIntelligenceAgent" -> reporting(text, lower);
            default -> "No deterministic rules are registered for this agent.";
        };
        String summary = "Rule-based Java analysis completed";
        return AgentResult.completed(agent, summary, "Analysis mode: LOCAL_JAVA_RULES (no external AI/API).\nInput: "
            + abbreviate(text, 700) + "\n\n" + details);
    }

    private static String plan(String input, String s) {
        List<String> risks = new ArrayList<>();
        if (has(s, "payment", "card", "billing")) risks.add("Payment correctness, declined/invalid payment, and duplicate submission");
        if (has(s, "guest", "checkout")) risks.add("Guest checkout path, required fields, and account-creation bypass");
        if (has(s, "address", "saved address")) risks.add("Address selection, editing, validation, and persistence");
        if (has(s, "login", "account", "session")) risks.add("Authentication state, session expiry, and access control");
        if (has(s, "search", "filter", "sort")) risks.add("Search/filter correctness, empty results, and boundary inputs");
        if (risks.isEmpty()) risks.add("Input validation, primary success path, negative path, boundary values, and recovery behavior");
        return "REQUIREMENT\n" + (input.isBlank() ? "(empty requirement)" : input)
            + "\n\nRISK AREAS\n- " + String.join("\n- ", risks)
            + "\n\nTEST DESIGN\n- Positive: complete the main user journey with valid data."
            + "\n- Negative: omit or invalidate each required field and verify actionable feedback."
            + "\n- Boundary: test minimum/maximum lengths, empty values, and repeated submission."
            + "\n- State: refresh/back navigation and verify persisted state remains consistent."
            + "\n\nEXIT CRITERIA\n- Expected UI state and persisted outcome are verified; no duplicate transaction; no console/network errors relevant to the journey.";
    }

    private static String generateCases(String input, String s) {
        List<String> cases = new ArrayList<>();
        cases.add("Scenario: Complete the primary journey with valid input\n  Given the user is on the relevant page\n  When the user submits valid information\n  Then the expected success state is displayed");
        if (has(s, "checkout", "payment", "order")) {
            cases.add("Scenario: Reject invalid payment details\n  Given the user has items ready for checkout\n  When the user submits invalid payment details\n  Then payment is not completed and a clear validation message is shown");
            cases.add("Scenario: Prevent duplicate order submission\n  Given the user is ready to place an order\n  When the user submits the order more than once\n  Then only one order is created");
        }
        if (has(s, "guest", "checkout")) cases.add("Scenario: Complete checkout as a guest\n  Given the user is not signed in\n  When the user completes the required checkout details\n  Then the order can be placed without creating an account");
        if (has(s, "address")) cases.add("Scenario: Select and edit a saved address\n  Given the user has a saved address\n  When the user selects or edits that address\n  Then the selected address is used and validated");
        if (has(s, "login", "password", "authentication")) cases.add("Scenario: Reject invalid credentials\n  Given the user is on the sign-in page\n  When the user enters invalid credentials\n  Then access is denied and a safe error is displayed");
        return "SUGGESTED GHERKIN (review before adding to the suite)\n" + String.join("\n\n", cases)
            + "\n\nSource requirement: " + input;
    }

    private static String testData(String input, String s) {
        List<String> data = new ArrayList<>();
        data.add("Valid name: Priya Sharma"); data.add("Valid email: qa.user@example.test");
        if (has(s, "checkout", "payment", "order")) {
            data.add("Synthetic item: SKU-TEST-001, quantity 1");
            data.add("Boundary quantity: 0, 1, maximum allowed, maximum + 1");
            data.add("Payment cases: approved test token, declined test token, expired test token (use provider sandbox tokens only)");
        }
        if (has(s, "address", "checkout")) data.add("Synthetic address: 100 Test Street, Testville, CA 90000, US");
        data.add("Invalid values: empty string, whitespace-only, malformed email, overlong text, unexpected punctuation");
        return "SYNTHETIC TEST DATA\n- " + String.join("\n- ", data)
            + "\n\nDATA SAFETY\n- Do not use real customer, payment-card, or production personal data."
            + "\n- Generate unique records per test; clean them up after execution."
            + "\n- Keep test data deterministic and store secrets in a test secret manager.\nRequirement: " + input;
    }

    private static String regression(String s) {
        List<String> matched = new ArrayList<>();
        REGRESSION_AREAS.forEach((area, terms) -> { if (terms.stream().anyMatch(s::contains)) matched.add(area); });
        if (matched.isEmpty()) matched.add("No feature area matched confidently; run the focused component suite and smoke suite.");
        return "CHANGE-IMPACT AREAS\n- " + String.join("\n- ", matched)
            + "\n\nRECOMMENDED COVERAGE\n- Direct tests for the changed behavior."
            + "\n- Negative and boundary tests for affected validation."
            + "\n- One end-to-end happy path through each affected user journey."
            + "\n- Relevant smoke tests for shared navigation/session behavior."
            + "\n\nThis is keyword-based impact triage; inspect the actual diff and dependency graph before finalizing selection.";
    }

    private static String execution(String s) {
        return "EXECUTION CHECKLIST\n- Use an isolated browser context per scenario."
            + "\n- Prefer Chromium for the default smoke run; add Firefox/WebKit for cross-browser coverage."
            + "\n- Set explicit navigation/action timeouts and use condition-based waits, not fixed sleeps."
            + "\n- Capture screenshot, URL, console errors, and relevant network failures on failure."
            + "\n- Ensure cleanup runs in an after hook even when a step fails."
            + (has(s, "firefox") ? "\n- Firefox was mentioned: include a Firefox execution lane." : "")
            + (has(s, "webkit", "safari") ? "\n- WebKit/Safari was mentioned: include a WebKit execution lane." : "");
    }

    private static String locators(String s) {
        List<String> hints = new ArrayList<>();
        if (has(s, "button", "submit", "click")) hints.add("Prefer getByRole(BUTTON, { name: ... }) with an accessible name.");
        if (has(s, "label", "input", "field", "email", "password")) hints.add("Prefer getByLabel(...) or getByPlaceholder(...) for form controls.");
        if (has(s, "text", "heading", "message")) hints.add("Prefer getByText(...) for stable user-visible content and getByRole(HEADING, ...) for headings.");
        if (hints.isEmpty()) hints.add("Inspect the DOM and prefer role/name, label, placeholder, and stable test-id locators in that order.");
        return "LOCATOR RECOMMENDATIONS\n- " + String.join("\n- ", hints)
            + "\n- Use getByTestId(...) when the application exposes a stable test contract."
            + "\n- Avoid positional selectors, brittle CSS chains, and XPath tied to layout."
            + "\n- Verify uniqueness with count() before interacting. No locator was changed automatically.";
    }

    private static String selfHealing(String s) {
        String cause = has(s, "timeout", "timed out") ? "The expected element/state may not have become ready before the timeout."
            : has(s, "strict mode", "multiple elements", "not unique") ? "The locator may match more than one element."
            : has(s, "not found", "no element", "locator") ? "The locator may be stale, incorrect, or scoped too broadly."
            : has(s, "net::", "connection", "network") ? "The page or dependent request may have a navigation/network issue."
            : "The supplied evidence does not identify a specific failure class.";
        return "DIAGNOSTIC HYPOTHESIS\n- " + cause
            + "\n\nSAFE RECOVERY STEPS\n- Re-check the current DOM and accessible name."
            + "\n- Wait for the relevant state/response instead of adding a fixed sleep."
            + "\n- Narrow locator scope and assert uniqueness."
            + "\n- Re-run the original assertion unchanged after a reviewed test-code fix."
            + "\n\nNo locator or assertion was modified; this agent never converts a failure into a pass.";
    }

    private static String failure(String s) {
        List<String> facts = new ArrayList<>();
        if (has(s, "timeout", "timed out")) facts.add("Evidence contains a timeout indicator.");
        if (has(s, "locator", "selector", "element")) facts.add("Evidence references a locator/element.");
        if (has(s, "assert", "expected", "actual")) facts.add("Evidence contains assertion-related wording.");
        if (has(s, "500", "502", "503", "net::", "network")) facts.add("Evidence contains a possible service/network indicator.");
        if (facts.isEmpty()) facts.add("No recognized failure signature was found in the supplied text.");
        return "OBSERVED TEXT SIGNALS\n- " + String.join("\n- ", facts)
            + "\n\nNEXT DIAGNOSTIC STEPS\n- Inspect the first failing stack-trace frame and the exact assertion."
            + "\n- Check screenshot, page URL, console output, and failed network requests."
            + "\n- Reproduce the scenario alone, then in the full suite to detect state leakage."
            + "\n\nSignals are derived only from the supplied evidence; they are not proof of root cause.";
    }

    private static String rootCause(String s) {
        List<String> candidates = new ArrayList<>();
        if (has(s, "timeout", "timed out")) candidates.add("1. Readiness/synchronization issue — medium confidence; verify response timing and visible/enabled state.");
        if (has(s, "locator", "selector", "element", "strict mode")) candidates.add("2. Locator mismatch or ambiguity — medium confidence; inspect DOM, accessible name, and match count.");
        if (has(s, "500", "502", "503", "net::", "network")) candidates.add("3. Application/dependency availability — medium confidence; inspect request status and service logs.");
        if (has(s, "assert", "expected", "actual")) candidates.add("4. Product behavior differs from expected behavior — low/medium confidence; validate requirement and actual state.");
        if (candidates.isEmpty()) candidates.add("1. Insufficient evidence to rank a cause — low confidence; collect stack trace, screenshot, URL, console, and network evidence.");
        return "ROOT-CAUSE CANDIDATES\n- " + String.join("\n- ", candidates)
            + "\n\nConfidence is heuristic and must be confirmed with runtime evidence.";
    }

    private static String codeReview(String code, String s) {
        List<String> findings = new ArrayList<>();
        if (Pattern.compile("Thread\\.sleep\\s*\\(").matcher(code).find()) findings.add("Replace Thread.sleep with Playwright auto-waiting or an explicit condition-based wait.");
        if (Pattern.compile("catch\\s*\\([^)]*\\)\\s*\\{\\s*}").matcher(code).find()) findings.add("Avoid empty catch blocks; preserve diagnostic context and fail when appropriate.");
        if (has(s, "xpath", "//div", "nth(", "nth-child")) findings.add("Review positional/XPath selectors; prefer accessible role/name/label or stable test IDs.");
        if (has(s, "asserttrue", "assertequals", "assertthat")) findings.add("Ensure assertions verify user-visible outcomes and include useful failure messages.");
        if (findings.isEmpty()) findings.add("No configured anti-pattern matched. Manually review assertions, locator stability, cleanup, and test isolation.");
        return "STATIC REVIEW FINDINGS\n- " + String.join("\n- ", findings)
            + "\n\nScope: lightweight text-pattern checks only; this is not a compiler, security scanner, or full semantic code review.";
    }

    private static String reporting(String input, String s) {
        // Trend block is prepended by ReportingIntelligenceAgent.summarizeWithTrend as "TREND: …\n---\n"
        String trendLine = "";
        String runEvidence = input;
        if (input.startsWith("TREND:")) {
            int sep = input.indexOf("\n---\n");
            if (sep > 0) {
                trendLine = input.substring(0, sep).trim();
                runEvidence = input.substring(sep + 5).trim();
            }
        }
        StringBuilder out = new StringBuilder();
        if (!trendLine.isBlank()) {
            out.append("TREND ANALYSIS\n").append(trendLine).append("\n\n");
        }
        out.append("EXECUTION SUMMARY\n").append(runEvidence.isBlank() ? "No run evidence supplied." : runEvidence)
            .append("\n\nQUALITY OBSERVATIONS\n- Review failed scenarios before treating the run as release-ready.")
            .append("\n- Distinguish scenario pass/fail from agent analysis status.")
            .append("\n- Use screenshots and failure evidence to prioritize triage.")
            .append("\n- Track repeated failures and duration changes across archived report.json files.")
            .append("\n\nThis summary is generated from the supplied run text; no historical trend data is inferred beyond what was provided.");
        return out.toString();
    }

    private static boolean has(String s, String... terms) { for (String term : terms) if (s.contains(term)) return true; return false; }
    private static String abbreviate(String s, int max) { return s.length() <= max ? s : s.substring(0, max) + "…"; }
}
