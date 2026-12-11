package com.qa.ui.steps;

import com.qa.common.MarkdownRunLogger;
import com.qa.ui.base.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Hooks {
    @Before
    public void startBrowser() {
        DriverFactory.initDriver();
    }

    @After
    public void stopBrowser(Scenario scenario) throws IOException {
        try {
            if (scenario.isFailed()) {
                var driver = DriverFactory.getDriver();
                String currentUrl = driver.getCurrentUrl();
                byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                Path screenshotPath = Path.of(
                        "target",
                        "cucumber-ui-reports",
                        "screenshots",
                        safeFileName(scenario.getName()) + "-" + safeFileName(scenario.getId()) + ".png"
                );
                Files.createDirectories(screenshotPath.getParent());
                Files.write(screenshotPath, screenshot);
                scenario.attach(screenshot, "image/png", "Failed scenario screenshot");
                MarkdownRunLogger.setScenarioContext(
                        scenario.getId(),
                        "Current URL: " + currentUrl + System.lineSeparator()
                                + "Screenshot path: " + screenshotPath
                );
            }
        } finally {
            DriverFactory.quitDriver();
        }
    }

    private String safeFileName(String scenarioName) {
        return scenarioName.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
