package com.qa.ui.base;

import com.qa.common.MarkdownRunLogger;
import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Result;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestRunFinished;
import io.cucumber.plugin.event.TestRunStarted;
import io.cucumber.plugin.event.TestStepFinished;
import org.openqa.selenium.WebDriver;

import java.net.URI;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class CucumberMarkdownPlugin implements ConcurrentEventListener {
    private final ConcurrentMap<String, ScenarioState> scenarioStates = new ConcurrentHashMap<>();

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestRunStarted.class, this::onTestRunStarted);
        publisher.registerHandlerFor(TestStepFinished.class, this::onTestStepFinished);
        publisher.registerHandlerFor(TestCaseFinished.class, this::onTestCaseFinished);
        publisher.registerHandlerFor(TestRunFinished.class, this::onTestRunFinished);
    }

    private void onTestRunStarted(TestRunStarted event) {
        scenarioStates.clear();
        MarkdownRunLogger.reset("Selenium Cucumber UI Suite");
    }

    private void onTestStepFinished(TestStepFinished event) {
        Result result = event.getResult();
        if (result.getStatus() == Status.PASSED || result.getStatus() == Status.SKIPPED) {
            return;
        }

        String scenarioId = event.getTestCase().getId().toString();
        ScenarioState state = scenarioStates.computeIfAbsent(scenarioId, ignored -> new ScenarioState());
        if (event.getTestStep() instanceof PickleStepTestStep pickleStep) {
            state.failedStep = pickleStep.getStepText();
        }
        state.currentUrl = currentUrl();
    }

    private void onTestCaseFinished(TestCaseFinished event) {
        var testCase = event.getTestCase();
        Result result = event.getResult();
        boolean passed = result.getStatus() == Status.PASSED;
        ScenarioState state = scenarioStates.remove(testCase.getId().toString());
        String context = state == null ? null : state.currentUrl;
        String hookContext = MarkdownRunLogger.getScenarioContext(testCase.getId().toString());
        if (hookContext != null && !hookContext.isBlank()) {
            context = context == null || context.isBlank()
                    ? hookContext
                    : context + System.lineSeparator() + hookContext;
        }

        String activeUrl = currentUrl();
        if (activeUrl != null) {
            context = context == null || context.isBlank()
                    ? "Current URL: " + activeUrl
                    : context + System.lineSeparator() + "Current URL at scenario finish: " + activeUrl;
        }

        Throwable error = result.getError();
        URI uri = testCase.getUri();
        MarkdownRunLogger.recordScenario(
                uri == null ? "unknown feature" : uri.toString(),
                testCase.getLine(),
                testCase.getName(),
                testCase.getTags(),
                passed ? "PASS" : "FAIL",
                result.getDuration().toMillis(),
                state == null ? null : state.failedStep,
                error == null ? (passed ? null : result.getStatus().name()) : error.getMessage(),
                MarkdownRunLogger.stackTrace(error),
                context
        );
    }

    private void onTestRunFinished(TestRunFinished event) {
        MarkdownRunLogger.flushToMarkdown();
        scenarioStates.clear();
    }

    private String currentUrl() {
        try {
            WebDriver driver = DriverFactory.getDriver();
            return "Current URL: " + driver.getCurrentUrl();
        } catch (IllegalStateException | org.openqa.selenium.WebDriverException ignored) {
            return null;
        }
    }

    private static final class ScenarioState {
        private volatile String failedStep;
        private volatile String currentUrl;
    }
}
