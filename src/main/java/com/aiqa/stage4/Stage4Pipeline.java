package com.aiqa.stage4;

import com.aiqa.generator.RequirementToTestGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Stage 4 local pipeline: generate drafts, statically validate, optionally inspect a live DOM,
 * and produce a traceable report. It intentionally does not auto-promote or auto-pass tests.
 */
public final class Stage4Pipeline {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private Stage4Pipeline() {}

    public static void main(String[] args) throws Exception {
        Map<String,String> opts = parse(args);
        String requirement = opts.get("--requirement");
        if (requirement == null || requirement.isBlank()) {
            String file = opts.getOrDefault("--file", "requirements/requirement.txt");
            if (!Files.exists(Path.of(file))) throw new IllegalArgumentException(
                "Provide --requirement \"...\" or create " + file);
        }
        Path output = Path.of(opts.getOrDefault("--output", "target/stage4"));
        Path generated = output.resolve("generated-tests");
        List<String> generatorArgs = new ArrayList<>();
        if (requirement != null) { generatorArgs.add("--requirement"); generatorArgs.add(requirement); }
        else { generatorArgs.add("--file"); generatorArgs.add(opts.getOrDefault("--file","requirements/requirement.txt")); }
        generatorArgs.add("--output"); generatorArgs.add(generated.toString());
        RequirementToTestGenerator.main(generatorArgs.toArray(String[]::new));

        var validation = new GeneratedArtifactValidator().validate(generated);
        Map<String,Object> report = new LinkedHashMap<>();
        report.put("stage", 4); report.put("generatedAt", Instant.now().toString());
        report.put("requirement", requirement == null ? Files.readString(Path.of(opts.getOrDefault("--file","requirements/requirement.txt"))) : requirement);
        report.put("pipelineStatus", "GENERATED_REQUIRES_REVIEW");
        report.put("executionStatus", "NOT_EXECUTED");
        report.put("validation", validation);
        report.put("domInspection", Map.of("status","NOT_REQUESTED",
            "note","Supply --inspect-url to capture live DOM evidence. DOM inspection does not prove application behavior."));
        String inspectUrl = opts.get("--inspect-url");
        if (inspectUrl != null && !inspectUrl.isBlank()) {
            var dom = new DomInspectionService().inspect(inspectUrl, output.resolve("dom"), 
                Boolean.parseBoolean(opts.getOrDefault("--headless","true")));
            report.put("domInspection", Map.of("status","CAPTURED", "url",dom.url(),
                "title",dom.title(), "interactiveElementCount",dom.interactiveElementCount(),
                "note","Review locator-evidence.md and compare evidence with generated selectors."));
        }
        Files.createDirectories(output);
        JSON.writerWithDefaultPrettyPrinter().writeValue(output.resolve("stage4-report.json").toFile(), report);
        writeGuide(output, generated, inspectUrl != null);
        System.out.println("STAGE 4 completed: " + output.toAbsolutePath());
        System.out.println("Static validation: " + validation.scenarios() + " scenarios, "
            + validation.steps() + " steps, " + validation.todoActions() + " TODO actions.");
        System.out.println("Status: GENERATED_REQUIRES_REVIEW (not executed or auto-approved).");
        System.out.println("Report: " + output.resolve("stage4-report.json"));
    }
    private static Map<String,String> parse(String[] args) {
        Map<String,String> map=new LinkedHashMap<>();
        for(int i=0;i<args.length;i++) if(args[i].startsWith("--")) {
            String key=args[i]; map.put(key, i+1<args.length && !args[i+1].startsWith("--") ? args[++i] : "true");
        }
        return map;
    }
    private static void writeGuide(Path output, Path generated, boolean inspected) throws Exception {
        String guide = """
            # Stage 4 review and promotion

            Pipeline output: `%s`

            ## Required gates
            1. Confirm each scenario traces to an acceptance criterion.
            2. Review `generated-tests/REVIEW_BEFORE_EXECUTION.md`.
            3. If DOM inspection was run, inspect `dom/dom-snapshot.txt`, `dom/dom-elements.json`,
               and `dom/locator-evidence.md`; choose stable accessible locators and verify uniqueness.
            4. Replace every `page.todo(...)`, placeholder test value, and generic assertion.
            5. Run the generated tests in an isolated test environment using reviewed code only.
            6. Confirm the actual expected outcome and review screenshots/logs for failures.

            DOM inspection: %s

            Generated files remain drafts. The pipeline never copies them into `src/test`, never
            modifies the application, never retries by changing assertions, and never converts a
            failed test into a pass. `stage4-report.json` reports generation/inspection only.
            """.formatted(generated, inspected ? "captured; manual locator review required" : "not requested");
        Files.writeString(output.resolve("STAGE4_REVIEW_GATE.md"), guide, StandardCharsets.UTF_8);
    }
}
