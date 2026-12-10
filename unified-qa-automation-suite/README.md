# Unified QA Automation Suite

Java 17 test automation for ParaBank, combining Karate API tests, Selenium 4 and Cucumber UI tests, static analysis, and an OWASP ZAP baseline scan.

## Architecture

```text
Git Push -> Jenkins -> Parallel Karate API & Headless Selenium UI
         -> SonarQube Quality Gate -> OWASP ZAP Baseline -> HTML Dashboards
```

## Framework highlights

- **Thread-isolated browser sessions:** `ThreadLocal<WebDriver>` supports parallel-safe driver ownership; Selenium Manager resolves ChromeDriver.
- **Reusable API session setup:** `karate.callSingle` authenticates once and shares the ParaBank customer and primary account IDs with API scenarios.
- **Java/Karate interop:** `Java.type('com.qa.common.TestDataGenerator')` provides shared correlation IDs and random test data.
- **Layered test coverage:** API contract and workflow tests, UI smoke and negative scenarios, invalid-input checks, and explicit `401 Unauthorized` authentication-boundary checks. No stable ParaBank `403 Forbidden` contract is currently defined.
- **Diagnostics:** Failed UI scenarios attach screenshots; Karate and Cucumber produce HTML/JSON reports.

## Requirements

- JDK 17
- Maven 3.9+
- Chrome/Chromium for UI tests (Selenium Manager obtains the matching driver)
- Docker Compose for local SonarQube; Docker for the optional ZAP scan

## Run tests

```bash
# Compile test sources
mvn clean test-compile

# All discovered API and UI runners
mvn test -Denv=qa -Dkarate.env=qa -Dheadless=true

# API suite (Karate)
mvn test -Denv=qa -Dkarate.env=qa -Dtest=ApiKarateRunner

# API suite with Karate tag filtering
mvn test -Denv=qa -Dkarate.env=qa -Dtest=ApiKarateRunner -Dkarate.options="--tags @smoke"

# UI suite, with optional Cucumber tag filtering
mvn test -Denv=qa -Dheadless=true -Dtest=UiTestRunner
mvn test -Denv=qa -Dheadless=true -Dtest=UiTestRunner -Dcucumber.filter.tags="@smoke"

# Static analysis (requires a configured SonarQube server)
mvn sonar:sonar -Dsonar.projectKey=unified-qa-automation-suite
```

Set `-Denv=stage` or `-Dkarate.env=stage` to select an environment. Add `src/test/resources/config/stage.properties` before running against stage. Browser headless mode is controlled by `-Dheadless=true|false`.

## Local Jenkins, SonarQube, and ZAP setup

1. Install JDK 17, Maven, Docker/Compose, and Jenkins; configure Jenkins tools named `JDK17` and `Maven`, plus the Docker CLI for the ZAP stage.
2. Start local SonarQube with `docker compose up -d sonarqube`, open `http://localhost:9000`, complete initial setup, and create a project with key `unified-qa-automation-suite`.
3. Configure the Jenkins SonarQube server as `SonarQube-Local` (including its token/credentials) and install the SonarQube Scanner and HTML Publisher Jenkins plugins.
4. Create a Jenkins Pipeline job pointing at this repository's `Jenkinsfile`; ensure its agent can run Chrome headlessly and access Docker.
5. Start an authorized local application on `http://127.0.0.1:8080/`, then run the job with `ENV=qa`, `SUITE=ALL`, `HEADLESS=true`, and `RUN_SECURITY_SCANS=true`; inspect published API/UI/ZAP reports and the SonarQube quality gate.

The ZAP stage is restricted to the local application endpoint so a CI run does not scan the public ParaBank demo without authorization. Change that endpoint only to an application your team is authorized to test.
