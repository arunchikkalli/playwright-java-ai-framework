# Stage 3 — Requirement-to-Test Draft Generator

This stage adds a local Java command-line generator. It uses transparent keyword rules and templates; it does not call OpenAI, Ollama, or any external API.

## Generate from a command-line requirement

```bash
./generate-tests.sh "Checkout supports guest users and saved addresses"
```

Equivalent Maven command:

```bash
mvn -q -DskipTests compile exec:java \
  -Dexec.mainClass=com.aiqa.generator.RequirementToTestGenerator \
  '-Dexec.args=--requirement "Checkout supports guest users and saved addresses"'
```

## Generate from a requirement file

Edit `requirements/requirement.txt`, put the business requirement on one or more lines, and run:

```bash
./generate-tests.sh
```

You can also specify a different input file:

```bash
mvn -q -DskipTests compile exec:java \
  -Dexec.mainClass=com.aiqa.generator.RequirementToTestGenerator \
  '-Dexec.args=--file requirements/my-requirement.txt --output target/my-generated-tests'
```

## Output

Drafts are written to `target/generated-tests/`:

- `features/*.feature` — generated Cucumber scenarios.
- `java/com/aiqa/generated/<requirement>/Generated*Steps.java` — generated Cucumber glue.
- `java/com/aiqa/pages/generated/Generated*Page.java` — generated Playwright Page Object draft.
- `agent-analysis.json` and `agent-analysis.txt` — output from the existing local planning, case-generation, and test-data agents.
- `generation-manifest.json` — generated artifact list and scenario count.
- `REVIEW_BEFORE_EXECUTION.md` — review checklist and promotion instructions.

## Safety and accuracy boundary

Generated files remain under `target/generated-tests`; they are not added to the active test suite automatically. The generator cannot know an application's real DOM, accessible names, seeded data, or expected messages from a sentence alone. Review and adapt locators and test data before copying generated files into `src/test`. Some unsupported application-specific actions intentionally call `page.todo(...)`, which fails clearly until implemented. Set the real test URL with `-Dgenerated.baseUrl=https://your-test-application` when running reviewed generated tests.

The generator is deterministic rule/template automation, not an LLM. Its scenarios are drafts, not proof that the requirement is complete or that the application behaves as expected.
