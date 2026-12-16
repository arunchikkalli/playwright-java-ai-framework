package com.aiqa.stage4;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Static checks for generated artifacts. Results are advisory and do not imply runtime correctness. */
public final class GeneratedArtifactValidator {
    public ValidationResult validate(Path generatedRoot) throws IOException {
        List<String> findings = new ArrayList<>();
        List<Path> features;
        try (var stream = Files.walk(generatedRoot.resolve("features"))) {
            features = stream.filter(p -> p.toString().endsWith(".feature")).toList();
        }
        if (features.isEmpty()) findings.add("ERROR: no Cucumber feature file was generated.");
        int scenarios = 0, steps = 0;
        for (Path feature : features) {
            String content = Files.readString(feature, StandardCharsets.UTF_8);
            scenarios += count(content, "Scenario:");
            steps += (int) content.lines().filter(l -> l.stripLeading().matches("^(Given|When|Then|And|But)\\b.*")).count();
            if (!content.contains("@generated") || !content.contains("@draft"))
                findings.add("WARN: generated feature is missing draft safety tags: " + feature.getFileName());
            if (content.contains("Scenario:") && !content.contains("Then "))
                findings.add("WARN: feature has no explicit Then step: " + feature.getFileName());
        }
        List<Path> javaFiles;
        try (var stream = Files.walk(generatedRoot.resolve("java"))) {
            javaFiles = stream.filter(p -> p.toString().endsWith(".java")).toList();
        }
        int todoCount = 0;
        for (Path java : javaFiles) {
            String code = Files.readString(java, StandardCharsets.UTF_8);
            todoCount += count(code, "page.todo(");
            if (code.contains("CHANGE-ME"))
                findings.add("WARN: placeholder credentials remain in " + generatedRoot.relativize(java));
        }
        if (todoCount > 0) findings.add("WARN: " + todoCount + " application-specific TODO action(s) need implementation.");
        findings.add("INFO: static checks cannot prove locators, assertions, test data, or business outcomes.");
        return new ValidationResult(features.size(), javaFiles.size(), scenarios, steps, todoCount, findings);
    }
    private int count(String text, String token) {
        int n=0, at=0; while ((at=text.indexOf(token,at))>=0) { n++; at+=token.length(); } return n;
    }
    public record ValidationResult(int featureFiles, int javaFiles, int scenarios, int steps,
                                   int todoActions, List<String> findings) {}
}
