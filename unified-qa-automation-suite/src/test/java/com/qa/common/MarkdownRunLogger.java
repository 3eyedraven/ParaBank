package com.qa.common;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

public final class MarkdownRunLogger {
    private static final Path OUTPUT_FILE = Path.of("docs", "LATEST_RUN_DIAGNOSTICS.md");
    private static final ConcurrentLinkedQueue<ScenarioRecord> RECORDS = new ConcurrentLinkedQueue<>();
    private static final ConcurrentMap<String, String> SCENARIO_CONTEXT = new ConcurrentHashMap<>();
    private static volatile String suiteName = "Test Suite";
    private static volatile Instant executionTimestamp = Instant.now();

    private MarkdownRunLogger() {
    }

    public static synchronized void reset(String newSuiteName) {
        suiteName = newSuiteName;
        executionTimestamp = Instant.now();
        RECORDS.clear();
        SCENARIO_CONTEXT.clear();
        writeFile("");
    }

    public static void recordScenario(
            String featureFile,
            int lineNumber,
            String scenarioName,
            Collection<String> tags,
            String status,
            long durationMs,
            String failedStep,
            String errorMessage,
            String stackTrace,
            String extraContext
    ) {
        if (!"PASS".equals(status) && !"FAIL".equals(status)) {
            throw new IllegalArgumentException("Scenario status must be PASS or FAIL: " + status);
        }
        RECORDS.add(new ScenarioRecord(
                suiteName,
                featureFile,
                lineNumber,
                scenarioName,
                tags == null ? List.of() : List.copyOf(tags),
                status,
                durationMs,
                failedStep,
                errorMessage,
                stackTrace,
                extraContext
        ));
    }

    public static void setScenarioContext(String scenarioId, String extraContext) {
        if (scenarioId != null && extraContext != null && !extraContext.isBlank()) {
            SCENARIO_CONTEXT.merge(scenarioId, extraContext, (existing, additional) ->
                    existing + System.lineSeparator() + additional);
        }
    }

    public static String getScenarioContext(String scenarioId) {
        return scenarioId == null ? null : SCENARIO_CONTEXT.get(scenarioId);
    }

    public static synchronized void flushToMarkdown() {
        List<ScenarioRecord> records = new ArrayList<>(RECORDS);
        long passed = records.stream().filter(record -> "PASS".equals(record.status())).count();
        long failed = records.size() - passed;

        StringBuilder markdown = new StringBuilder()
                .append("# Latest Test Run Diagnostics\n\n")
                .append("- **Suite:** ").append(escapeInline(suiteName)).append('\n')
                .append("- **Execution timestamp (UTC):** ").append(executionTimestamp).append('\n')
                .append("- **Target environment:** ").append(escapeInline(targetEnvironment())).append('\n')
                .append("- **Summary:** ").append(passed).append(" passed, ")
                .append(failed).append(" failed (").append(records.size()).append(" total)\n\n")
                .append("## Scenario Results\n\n")
                .append("| Status | Feature:Line | Scenario | Duration (ms) |\n")
                .append("|---|---|---|---:|\n");

        for (ScenarioRecord record : records) {
            markdown.append("| ").append(record.status())
                    .append(" | ").append(escapeTable(record.featureFile() + ":" + record.lineNumber()))
                    .append(" | ").append(escapeTable(record.scenarioName()))
                    .append(" | ").append(record.durationMs()).append(" |\n");
        }

        markdown.append("\n## Detailed Failure Diagnostics\n\n");
        if (failed == 0) {
            markdown.append("No failures detected in this run.\n");
        } else {
            for (ScenarioRecord record : records) {
                if ("FAIL".equals(record.status())) {
                    appendFailure(markdown, record);
                }
            }
        }
        writeFile(markdown.toString());
    }

    public static String stackTrace(Throwable error) {
        if (error == null) {
            return "";
        }
        StringWriter buffer = new StringWriter();
        error.printStackTrace(new PrintWriter(buffer));
        List<String> lines = buffer.toString().lines().collect(Collectors.toList());
        int maxLines = 40;
        if (lines.size() > maxLines) {
            return String.join(System.lineSeparator(), lines.subList(0, maxLines))
                    + System.lineSeparator() + "... stack trace trimmed ...";
        }
        return String.join(System.lineSeparator(), lines);
    }

    private static void appendFailure(StringBuilder markdown, ScenarioRecord record) {
        markdown.append("### [FAIL] ").append(escapeInline(record.scenarioName())).append("\n\n")
                .append("- **Feature:** `").append(escapeInline(record.featureFile())).append(':')
                .append(record.lineNumber()).append("`\n")
                .append("- **Tags:** ").append(escapeInline(String.join(", ", record.tags()))).append('\n')
                .append("- **Failed step:** ").append(escapeInline(nonEmpty(record.failedStep(), "Not captured"))).append('\n')
                .append("- **Current URL / screenshot path / context:** ")
                .append(escapeInline(nonEmpty(record.extraContext(), "Not available"))).append('\n')
                .append("- **Error:** ").append(escapeInline(nonEmpty(record.errorMessage(), "No exception message available")))
                .append("\n\n```text\n")
                .append(nonEmpty(record.stackTrace(), "No stack trace available.").replace("```", "` ` `"))
                .append("\n```\n\n");
    }

    private static String targetEnvironment() {
        String environment = System.getProperty("env");
        if (environment == null || environment.isBlank()) {
            environment = "qa";
        }
        String karateEnvironment = System.getProperty("karate.env", "qa");
        try {
            String baseUrl = ConfigReader.getProperty("ui.base.url", "not configured");
            return "env=" + environment + "; karate.env=" + karateEnvironment + "; ui.base.url=" + baseUrl;
        } catch (IllegalStateException exception) {
            return "env=" + environment + "; karate.env=" + karateEnvironment
                    + "; ConfigReader: " + exception.getMessage();
        }
    }

    private static String nonEmpty(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String escapeInline(String value) {
        return nonEmpty(value, "").replace("\r", " ").replace("\n", " ").replace("`", "\\`");
    }

    private static String escapeTable(String value) {
        return escapeInline(value).replace("|", "\\|");
    }

    private static void writeFile(String contents) {
        try {
            Files.createDirectories(OUTPUT_FILE.getParent());
            Files.writeString(
                    OUTPUT_FILE,
                    contents,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write test diagnostics to " + OUTPUT_FILE, exception);
        }
    }

    private record ScenarioRecord(
            String suiteName,
            String featureFile,
            int lineNumber,
            String scenarioName,
            List<String> tags,
            String status,
            long durationMs,
            String failedStep,
            String errorMessage,
            String stackTrace,
            String extraContext
    ) {
    }
}
