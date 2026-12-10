package com.qa.api.runners;

import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import net.masterthought.cucumber.Configuration;
import net.masterthought.cucumber.ReportBuilder;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiKarateRunner {
    @Test
    void runApiFeaturesAndGenerateReport() throws IOException {
        Results results = Runner.path("classpath:features/api")
                .outputCucumberJson(true)
                .parallel(4);

        File reportDirectory = new File("target/cucumber-api-reports");
        Configuration configuration = new Configuration(reportDirectory, "ParaBank API");
        configuration.addClassifications("Environment", System.getProperty("karate.env", "qa"));
        configuration.addClassifications("Threads", "4");

        List<String> jsonFiles;
        try (Stream<Path> paths = Files.walk(Path.of(results.getReportDir()))) {
            jsonFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(Path::toString)
                    .collect(Collectors.toList());
        }
        new ReportBuilder(jsonFiles, configuration).generateReports();

        assertEquals(0, results.getFailCount(), results.getErrorMessages());
    }
}
