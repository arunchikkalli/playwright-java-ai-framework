package com.aiqa.generator;

import com.aiqa.ai.agents.AgentResult;
import com.aiqa.ai.orchestration.AgentOrchestrator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

/**
 * Generates reviewable Cucumber and Playwright Java drafts from a business requirement.
 * Uses deterministic local templates only. It does not inspect a live application's DOM.
 */
public final class RequirementToTestGenerator {
    private static final String DEFAULT_REQUIREMENT_FILE = "requirements/requirement.txt";

    private RequirementToTestGenerator() { }

    public static void main(String[] args) throws Exception {
        Map<String, String> options = parseArgs(args);
        String requirement = readRequirement(options);
        if (requirement.isBlank() || requirement.startsWith("#")) {
            System.err.println("No business requirement was supplied. Edit " + DEFAULT_REQUIREMENT_FILE
                    + " or pass --requirement \"your requirement\".");
            System.exit(2);
        }

        Path output = Path.of(options.getOrDefault("--output", "target/generated-tests"));
        String slug = slug(requirement);
        String featureName = title(requirement);
        String packageName = "com.aiqa.generated." + slug.replace('-', '_');
        String classSuffix = toClassSuffix(slug);

        List<ScenarioDraft> scenarios = buildScenarios(requirement);
        Set<String> uniqueSteps = new LinkedHashSet<>();
        for (ScenarioDraft scenario : scenarios) uniqueSteps.addAll(scenario.steps());

        Path featureDir = output.resolve("features");
        Path stepDir = output.resolve("java").resolve(packageName.replace('.', '/'));
        Path pageDir = output.resolve("java").resolve("com/aiqa/pages/generated");
        Files.createDirectories(featureDir);
        Files.createDirectories(stepDir);
        Files.createDirectories(pageDir);

        String featureFile = slug + ".feature";
        String stepsClass = "Generated" + classSuffix + "Steps";
        String pageClass = "Generated" + classSuffix + "Page";
        write(featureDir.resolve(featureFile), renderFeature(featureName, requirement, scenarios));
        write(stepDir.resolve(stepsClass + ".java"), renderSteps(packageName, stepsClass, pageClass, uniqueSteps));
        write(pageDir.resolve(pageClass + ".java"), renderPageObject(pageClass));

        List<AgentResult> agentResults = AgentOrchestrator.configured().plan(requirement);
        write(output.resolve("agent-analysis.txt"), renderAgentText(agentResults));
        write(output.resolve("agent-analysis.json"), renderAgentJson(agentResults));
        write(output.resolve("REVIEW_BEFORE_EXECUTION.md"), renderReviewGuide(requirement, featureFile,
                packageName, stepsClass, pageClass, scenarios.size()));
        write(output.resolve("generation-manifest.json"), renderManifest(requirement, featureFile,
                packageName, stepsClass, pageClass, scenarios));

        System.out.println("Requirement draft generation completed.");
        System.out.println("Requirement: " + requirement);
        System.out.println("Scenarios generated: " + scenarios.size());
        System.out.println("Output: " + output.toAbsolutePath());
        System.out.println("Feature: " + output.resolve("features").resolve(featureFile));
        System.out.println("Step definitions: " + stepDir.resolve(stepsClass + ".java"));
        System.out.println("Page Object: " + pageDir.resolve(pageClass + ".java"));
        System.out.println("Review REVIEW_BEFORE_EXECUTION.md before copying drafts into src/test.");
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++) {
            String key = args[i];
            if (!key.startsWith("--")) continue;
            if (i + 1 < args.length && !args[i + 1].startsWith("--")) result.put(key, args[++i]);
            else result.put(key, "true");
        }
        return result;
    }

    private static String readRequirement(Map<String, String> options) throws IOException {
        if (options.containsKey("--requirement")) return options.get("--requirement").trim();
        Path file = Path.of(options.getOrDefault("--file", DEFAULT_REQUIREMENT_FILE));
        if (!Files.exists(file)) return "";
        StringBuilder text = new StringBuilder();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                if (text.length() > 0) text.append(' ');
                text.append(trimmed);
            }
        }
        return text.toString().trim();
    }

    private static List<ScenarioDraft> buildScenarios(String requirement) {
        String s = requirement.toLowerCase(Locale.ROOT);
        List<ScenarioDraft> result = new ArrayList<>();
        boolean checkout = has(s, "checkout", "order", "purchase", "buy", "cart");
        boolean guest = has(s, "guest", "without account", "not signed in", "anonymous");
        boolean address = has(s, "address", "delivery", "shipping");
        boolean savedAddress = has(s, "saved address", "saved addresses", "existing address");
        boolean payment = has(s, "payment", "card", "billing", "transaction");
        boolean login = has(s, "login", "log in", "sign in", "authentication", "password");
        boolean search = has(s, "search", "filter", "sort", "find product");

        if (checkout) {
            List<String> steps = new ArrayList<>();
            steps.add("Given I am on the application");
            steps.add("When I add a product to the cart");
            if (guest) steps.add("And I proceed as a guest");
            if (address) steps.add("And I enter a delivery address");
            if (payment || has(s, "checkout", "order", "purchase", "buy")) steps.add("And I select a payment method");
            steps.add("And I place the order");
            steps.add("Then the order confirmation should be visible");
            result.add(new ScenarioDraft("Complete the primary checkout journey", steps));
        }
        if (savedAddress) {
            result.add(new ScenarioDraft("Select a saved delivery address", List.of(
                    "Given I am on the application",
                    "When I choose a saved delivery address",
                    "Then the selected delivery address should be visible")));
        }
        if (address && checkout) {
            result.add(new ScenarioDraft("Validate a missing delivery address", List.of(
                    "Given I am on the application",
                    "When I submit checkout without a delivery address",
                    "Then a delivery address validation message should be visible")));
        }
        if (payment && checkout) {
            result.add(new ScenarioDraft("Validate an invalid payment method", List.of(
                    "Given I am on the application",
                    "When I submit an invalid payment method",
                    "Then a payment validation message should be visible")));
        }

        if (login) {
            result.add(new ScenarioDraft("Sign in with valid credentials", List.of(
                    "Given I am on the application",
                    "When I submit valid login credentials",
                    "Then the account dashboard should be visible")));

            result.add(new ScenarioDraft("Reject invalid sign-in credentials", List.of(
                    "Given I am on the application",
                    "When I submit invalid login credentials",
                    "Then an authentication error should be visible")));

            if (has(s, "empty email", "blank email", "email is empty")) {
                result.add(new ScenarioDraft("Reject login with an empty email", List.of(
                        "Given I am on the application",
                        "When I submit login with an empty email and a valid password",
                        "Then the login form should reject the missing email")));
            }

            if (has(s, "empty password", "blank password", "password is empty")) {
                result.add(new ScenarioDraft("Reject login with an empty password", List.of(
                        "Given I am on the application",
                        "When I submit login with a valid email and an empty password",
                        "Then the login form should reject the missing password")));
            }

            if (has(s, "logout", "log out", "sign out")) {
                result.add(new ScenarioDraft("Customer logs out successfully", List.of(
                        "Given I am signed in to the application",
                        "When I sign out of the account",
                        "Then I should see the sign-in option")));
            }
        }

        if (search) {
            result.add(new ScenarioDraft("Search for a matching item", List.of(
                    "Given I am on the application",
                    "When I search for a product",
                    "Then matching search results should be visible")));
        }
        if (result.isEmpty()) {
            result.add(new ScenarioDraft("Verify the primary requirement outcome", List.of(
                    "Given I am on the application",
                    "When I perform the primary requirement action",
                    "Then the expected requirement outcome should be visible")));
        }
        return result;
    }

    private static String renderFeature(String featureName, String requirement, List<ScenarioDraft> scenarios) {
        StringBuilder out = new StringBuilder();
        out.append("@generated @draft\nFeature: ").append(featureName).append("\n")
                .append("  # Source requirement: ").append(oneLine(requirement)).append("\n")
                .append("  # Generated locally from deterministic templates; review before execution.\n\n");
        for (ScenarioDraft scenario : scenarios) {
            out.append("  Scenario: ").append(scenario.name()).append("\n");
            for (String step : scenario.steps()) out.append("    ").append(step).append("\n");
            out.append('\n');
        }
        return out.toString();
    }

    private static String renderSteps(String packageName, String stepsClass, String pageClass, Set<String> steps) {
        StringBuilder out = new StringBuilder();
        out.append("package ").append(packageName).append(";\n\n")
                .append("import com.aiqa.context.TestContext;\n")
                .append("import com.aiqa.pages.generated.").append(pageClass).append(";\n")
                .append("import io.cucumber.java.en.Given;\n")
                .append("import io.cucumber.java.en.When;\n")
                .append("import io.cucumber.java.en.Then;\n\n")
                .append("/** Generated draft. Review selectors, test data, and expected messages before execution. */\n")
                .append("public class ").append(stepsClass).append(" {\n")
                .append("    private final ").append(pageClass).append(" page;\n\n")
                .append("    public ").append(stepsClass).append("(TestContext context) {\n")
                .append("        this.page = new ").append(pageClass).append("(context);\n")
                .append("    }\n\n");
        int index = 1;
        for (String step : steps) {
            String keyword = step.startsWith("Given ") ? "Given" : step.startsWith("Then ") ? "Then" : "When";
            String expression = step.substring(keyword.length()).trim();
            out.append("    @").append(keyword).append("(\"").append(javaString(expression)).append("\")\n")
                    .append("    public void generatedStep").append(index).append("() {\n")
                    .append("        ").append(stepInvocation(expression)).append("\n")
                    .append("    }\n\n");
            index++;
        }
        return out.append("}\n").toString();
    }


    private static String stepInvocation(String expression) {
        return switch (expression) {
            case "I am on the application" ->
                    "page.openApplication();";

            case "I add a product to the cart" ->
                    "page.clickButton(\"Add to cart\");";

            case "I proceed as a guest" ->
                    "page.clickButton(\"Continue as guest\");";

            case "I enter a delivery address" ->
                    "page.fillField(\"Address\", System.getProperty(\"qa.address\", \"100 Test Street\"));";

            case "I select a payment method" ->
                    "page.todo(\"Confirm the payment control and sandbox test option for this application.\");";

            case "I place the order" ->
                    "page.clickButton(\"Place order\");";

            case "the order confirmation should be visible" ->
                    "page.assertTextVisible(\"Order confirmation\");";

            case "I choose a saved delivery address" ->
                    "page.clickText(\"Saved address\");";

            case "the selected delivery address should be visible" ->
                    "page.assertTextVisible(\"Saved address\");";

            case "I submit checkout without a delivery address" ->
                    "page.clickButton(\"Place order\");";

            case "a delivery address validation message should be visible" ->
                    "page.assertTextVisible(\"Address is required\");";

            case "I submit an invalid payment method" ->
                    "page.todo(\"Configure a provider-approved declined/invalid sandbox payment token and submit it.\");";

            case "a payment validation message should be visible" ->
                    "page.assertTextVisible(\"Payment\");";

            case "I submit valid login credentials" ->
                    "page.openLoginForm(); " +
                            "page.fillField(\"Email\", System.getenv().getOrDefault(\"QA_SHOP_EMAIL\", \"\")); " +
                            "page.fillField(\"Password\", System.getenv().getOrDefault(\"QA_SHOP_PASSWORD\", \"\")); " +
                            "page.clickButton(\"Sign in\");";

            case "the account dashboard should be visible" ->
                    "page.assertTextVisible(\"Sign out\");";

            case "I submit invalid login credentials" ->
                    "page.openLoginForm(); " +
                            "page.fillField(\"Email\", System.getenv().getOrDefault(\"QA_SHOP_EMAIL\", \"\")); " +
                            "page.fillField(\"Password\", System.getenv().getOrDefault(\"QA_SHOP_INVALID_PASSWORD\", \"InvalidPasswordForNegativeTest!\")); " +
                            "page.clickButton(\"Sign in\");";

            case "an authentication error should be visible" ->
                    "page.assertAuthenticationError();";

            case "I submit login with an empty email and a valid password" ->
                    "page.openLoginForm(); " +
                            "page.fillField(\"Email\", \"\"); " +
                            "page.fillField(\"Password\", System.getenv().getOrDefault(\"QA_SHOP_PASSWORD\", \"\")); " +
                            "page.clickButton(\"Sign in\");";

            case "the login form should reject the missing email" ->
                    "page.assertRequiredFieldInvalid(\"Email\");";

            case "I submit login with a valid email and an empty password" ->
                    "page.openLoginForm(); " +
                            "page.fillField(\"Email\", System.getenv().getOrDefault(\"QA_SHOP_EMAIL\", \"\")); " +
                            "page.fillField(\"Password\", \"\"); " +
                            "page.clickButton(\"Sign in\");";

            case "the login form should reject the missing password" ->
                    "page.assertRequiredFieldInvalid(\"Password\");";

            case "I am signed in to the application" ->
                    "page.openApplication(); " +
                            "page.openLoginForm(); " +
                            "page.fillField(\"Email\", System.getenv().getOrDefault(\"QA_SHOP_EMAIL\", \"\")); " +
                            "page.fillField(\"Password\", System.getenv().getOrDefault(\"QA_SHOP_PASSWORD\", \"\")); " +
                            "page.clickButton(\"Sign in\");";

            case "I sign out of the account" ->
                    "page.clickText(\"Sign out\");";

            case "I should see the sign-in option" ->
                    "page.assertTextVisible(\"Sign in\"); " +
                            "page.assertTextNotVisible(\"Sign out\");";

            case "I search for a product" ->
                    "page.fillField(\"Search\", System.getProperty(\"qa.searchTerm\", \"test\")); " +
                            "page.pressEnterInField(\"Search\");";

            case "matching search results should be visible" ->
                    "page.assertTextVisible(\"Search results\");";

            default ->
                    "page.todo(\"Implement the application-specific action for: " +
                            javaString(expression) + "\");";
        };
    }

    private static String renderPageObject(String pageClass) {
        return """
                package com.aiqa.pages.generated;

                import com.aiqa.context.TestContext;
                import com.microsoft.playwright.options.AriaRole;
                import com.microsoft.playwright.Locator;
                import com.microsoft.playwright.Page;
                import com.microsoft.playwright.options.WaitForSelectorState;

                /** Generated Playwright Page Object draft. Verify accessible names against the real DOM. */
                public class %s {
                    private final Page page;

                    public %s(TestContext context) { this.page = context.getPage(); }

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
                        Locator button = page.getByRole(
                                AriaRole.BUTTON,
                                new Page.GetByRoleOptions().setName("Sign in"));

                        Locator link = page.getByRole(
                                AriaRole.LINK,
                                new Page.GetByRoleOptions().setName("Sign in"));

                        if (button.count() == 1) {
                            button.click();
                        } else if (link.count() == 1) {
                            link.click();
                        } else {
                            throw new AssertionError(
                                    "Could not find exactly one Sign in button or link. "
                                    + "Buttons: " + page.locator("button:visible").allTextContents()
                                    + "; links: " + page.locator("a:visible").allTextContents());
                        }

                        page.locator("#sign-in-email").waitFor(
                                new Locator.WaitForOptions()
                                        .setState(WaitForSelectorState.VISIBLE));
                        page.locator("#sign-in-password").waitFor(
                                new Locator.WaitForOptions()
                                        .setState(WaitForSelectorState.VISIBLE));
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
                """.formatted(pageClass, pageClass);
    }

    private static String renderReviewGuide(String requirement, String featureFile, String packageName,
                                            String stepsClass, String pageClass, int scenarioCount) {
        return """
                # Review generated test drafts before execution

                **Requirement:** %s

                **Generated scenarios:** %d

                ## Files
                - `features/%s`
                - `java/%s/%s.java`
                - `java/com/aiqa/pages/generated/%s.java`
                - `agent-analysis.json` and `agent-analysis.txt`

                ## Required review
                1. Confirm every generated scenario represents the acceptance criteria.
                2. Set the real application URL with `-Dgenerated.baseUrl=...` (for the Playwright Playground shop, use `https://playwright-playground.com/shop`).
                3. Inspect the application's DOM and verify button names, labels, messages, and navigation.
                4. Replace any `page.todo(...)` draft with a real application action and sandbox data.
                5. Supply test-only credentials through QA_SHOP_EMAIL, QA_SHOP_PASSWORD, and optionally QA_SHOP_INVALID_PASSWORD environment variables or CI secrets.
                6. Check that test setup creates the required product, saved address, account, and payment sandbox state.
                7. Only then copy the feature and Java files into the project's `src/test` tree and execute them.

                ## Promote after review
                Copy the generated feature into `src/test/resources/features/`.
                Copy the generated step class into `src/test/java/%s/` and the Page Object into `src/test/java/com/aiqa/pages/generated/`.
                Add `%s` to the Cucumber glue configuration in `RunCucumberTest.java` if the generated package is not already scanned.

                ## Important limitations
                - Generation is deterministic Java template/rule processing, not an LLM.
                - The generator cannot infer real selectors, product state, APIs, or acceptance criteria that are absent from the requirement.
                - Generated files are drafts and are intentionally written under `target/generated-tests`, not activated automatically.
                - `page.todo(...)` throws until a human implements the missing application-specific behavior.
                """.formatted(oneLine(requirement), scenarioCount, featureFile,
                packageName.replace('.', '/'), stepsClass, pageClass,
                packageName.replace('.', '/'), packageName);
    }

    private static String renderManifest(String requirement, String featureFile, String packageName,
                                         String stepsClass, String pageClass, List<ScenarioDraft> scenarios) {
        StringBuilder json = new StringBuilder("{\n  \"generatedAt\": \"")
                .append(Instant.now()).append("\",\n  \"mode\": \"LOCAL_JAVA_RULE_TEMPLATES\",\n  \"requirement\": \"")
                .append(jsonEscape(requirement)).append("\",\n  \"featureFile\": \"")
                .append(jsonEscape(featureFile)).append("\",\n  \"stepDefinitions\": \"")
                .append(jsonEscape(packageName + "." + stepsClass)).append("\",\n  \"pageObject\": \"com.aiqa.pages.generated.")
                .append(pageClass).append("\",\n  \"scenarios\": [\n");
        for (int i = 0; i < scenarios.size(); i++) {
            ScenarioDraft scenario = scenarios.get(i);
            json.append("    {\"name\": \"").append(jsonEscape(scenario.name())).append("\", \"steps\": ")
                    .append(scenario.steps().size()).append("}");
            if (i + 1 < scenarios.size()) json.append(',');
            json.append('\n');
        }
        return json.append("  ],\n  \"requiresHumanReview\": true\n}\n").toString();
    }

    private static String renderAgentText(List<AgentResult> results) {
        StringBuilder out = new StringBuilder("LOCAL JAVA AGENT ANALYSIS\nNo external AI/API is used.\n\n");
        for (AgentResult result : results) out.append("=== ").append(result.agent()).append(" | ")
                .append(result.status()).append(" ===\n").append(result.summary()).append('\n')
                .append(result.details()).append("\n\n");
        return out.toString();
    }

    private static String renderAgentJson(List<AgentResult> results) {
        StringBuilder out = new StringBuilder("{\n  \"analysisMode\": \"LOCAL_JAVA_RULES\",\n  \"agentResults\": [\n");
        for (int i = 0; i < results.size(); i++) {
            AgentResult r = results.get(i);
            out.append("    {\"agent\":\"").append(jsonEscape(r.agent())).append("\",\"status\":\"")
                    .append(jsonEscape(r.status())).append("\",\"summary\":\"").append(jsonEscape(r.summary()))
                    .append("\",\"details\":\"").append(jsonEscape(r.details())).append("\",\"timestamp\":\"")
                    .append(r.timestamp()).append("\"}");
            if (i + 1 < results.size()) out.append(',');
            out.append('\n');
        }
        return out.append("  ]\n}\n").toString();
    }

    private static void write(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    private static boolean has(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }

    private static String title(String requirement) {
        String cleaned = requirement.replaceAll("[^\\p{L}\\p{N} ]", " ").trim();
        if (cleaned.isEmpty()) return "Generated Requirement";
        String[] words = cleaned.split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private static String slug(String text) {
        String value = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (value.isBlank()) value = "business-requirement";
        if (value.length() <= 48) return value;
        String shortened = value.substring(0, 48);
        int boundary = shortened.lastIndexOf('-');
        return (boundary > 0 ? shortened.substring(0, boundary) : shortened).replaceAll("-$", "");
    }

    private static String toClassSuffix(String slug) {
        StringBuilder result = new StringBuilder();
        for (String part : slug.split("-")) if (!part.isBlank())
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return result.length() == 0 ? "Requirement" : result.toString();
    }

    private static String oneLine(String value) { return value.replaceAll("\\s+", " ").trim(); }
    private static String javaString(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " "); }
    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
    }

    private record ScenarioDraft(String name, List<String> steps) { }
}

