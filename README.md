# Unified QA Automation Suite (ParaBank Banking Domain)

An enterprise-grade, unified **UI + API + Security Test Automation Framework** built on **Java 25** and **Apache Maven**. This single-repository architecture eliminates redundant CI/CD pipelines, configuration drift, and utility duplication by housing **Selenium 4 + Cucumber BDD (UI)** and **Karate DSL (API & Security)** side-by-side over a shared core utilities layer.

---

## Key Architectural Highlights

* **Unified Multi-Suite Architecture:** Combines **Karate DSL 1.5.2** (API functional, contract, data-driven, and negative security testing) and **Selenium 4 + Cucumber 7.20.1** (Page Object Model + BDD UI workflows) in one Maven codebase.
* **Thread-Safe Parallel Execution:** Uses `ThreadLocal<WebDriver>` in `DriverFactory` for isolated Chrome sessions and Karate's multi-threaded parallel runner (`4` worker threads) with `karate.callSingle()` authentication caching.
* **AI-Assisted Exploratory Testing & Auto-Triage:**
  * Explored live ParaBank workflows and verified resilient DOM locators using **Playwright MCP** with GitHub Copilot Agent mode (`docs/PARABANK_UI_TEST_SCENARIOS.md`).
  * Integrated an automated, auto-overwriting Markdown execution diagnostics logger (`docs/LATEST_RUN_DIAGNOSTICS.md`) for rapid failure root-cause analysis.
* **Shift-Left Quality & Security Gates:** Configured with a declarative **Jenkinsfile**, containerized **SonarQube** static code analysis (`docker-compose.yml`), and **OWASP ZAP** baseline dynamic scanning boundaries.
* **Comprehensive Interview & Architecture Study Guides:** Includes line-by-line technical walkthroughs for both the API suite (`docs/API_SUITE_DEEP_DIVE.md`) and UI suite (`docs/UI_SUITE_DEEP_DIVE.md`).

---

## Tech Stack

| Layer | Technology / Version | Purpose |
| :--- | :--- | :--- |
| **Language & Runtime** | **Java 25 (JDK 25)** | Core programming language and JVM execution runtime |
| **Build & Dependency Mgmt** | **Apache Maven** (`maven-surefire-plugin`) | Dependency alignment (`junit-bom` 5.11.4), CLI property forwarding (`-Denv`, `-Dheadless`, `-Dkarate.env`) |
| **API Automation** | **Karate DSL 1.5.2** (`karate-junit5`) | HTTP client, GraalJS engine, fuzzy JSON schema matchers, JsonPath filtering, and API chaining |
| **UI Automation** | **Selenium WebDriver 4** + **Selenium Manager** | W3C WebDriver browser automation with zero manual driver binary management |
| **BDD & Test Runners** | **Cucumber 7.20.1** + **JUnit 5 Platform Suite** | Gherkin feature specifications, `@Before`/`@After` hooks, and parallel JUnit 5 suite runners |
| **Reporting & Diagnostics** | **Masterthought Cucumber Reporting 5.8.4**, Native Karate HTML, Custom Markdown Logger | Rich HTML dashboards, embedded failure PNG screenshots, and auto-overwriting `LATEST_RUN_DIAGNOSTICS.md` |
| **CI/CD & Security** | **Jenkins**, **SonarQube (Docker)**, **OWASP ZAP** | Automated pipeline orchestration, static code quality gates, and safe local DAST scanning |

---

## Project Structure

```text
unified-qa-automation-suite/
├── pom.xml                                                 # Unified Maven build, JUnit 5 BOM & Surefire config
├── Jenkinsfile                                             # Parameterized CI/CD pipeline (API, UI, SonarQube, ZAP)
├── docker-compose.yml                                      # Local SonarQube container setup
├── README.md                                               # Project overview, setup & execution guide
├── docs/
│   ├── API_SUITE_DEEP_DIVE.md                              # Line-by-line technical guide for the Karate API suite
│   ├── UI_SUITE_DEEP_DIVE.md                               # Line-by-line technical guide for the Selenium/Cucumber UI suite
│   ├── PARABANK_UI_TEST_SCENARIOS.md                       # Exploratory UI test matrix & DOM-verified locators
│   └── LATEST_RUN_DIAGNOSTICS.md                           # Auto-generated latest run pass/fail log (git-ignored)
└── src/
    └── test/
        ├── java/
        │   └── com/qa/
        │       ├── common/
        │       │   ├── ConfigReader.java                   # Environment properties & CLI -D override loader
        │       │   ├── TestDataGenerator.java              # Thread-safe random data & correlation ID generator
        │       │   └── MarkdownRunLogger.java              # Overwrites LATEST_RUN_DIAGNOSTICS.md after each run
        │       ├── api/
        │       │   └── runners/
        │       │       └── ApiKarateRunner.java            # Parallel Karate JUnit 5 runner + Cucumber HTML builder
        │       └── ui/
        │           ├── base/
        │           │   ├── DriverFactory.java              # ThreadLocal<WebDriver> & headless Chrome options
        │           │   └── CucumberMarkdownPlugin.java     # Cucumber event listener feeding MarkdownRunLogger
        │           ├── pages/
        │           │   ├── BasePage.java                   # Explicit WebDriverWait & safe interaction wrappers
        │           │   ├── LoginPage.java                  # Auth & self-healing user registration fallback
        │           │   ├── AccountsOverviewPage.java       # Account table parsing & activity navigation
        │           │   ├── OpenNewAccountPage.java         # Async dropdown handling & account creation
        │           │   ├── TransferFundsPage.java          # Inter-account fund transfers
        │           │   ├── BillPayPage.java                # Bill pay form & validation error extraction
        │           │   └── FindTransactionsPage.java       # Transaction search by amount & result table parsing
        │           ├── steps/
        │           │   ├── Hooks.java                      # WebDriver lifecycle & failure screenshot embedding
        │           │   └── ParaBankUiSteps.java            # Cucumber step definitions & JUnit assertions
        │           └── runners/
        │               └── UiTestRunner.java               # JUnit 5 Platform Suite runner for Cucumber UI tests
        └── resources/
            ├── karate-config.js                            # Dynamic environment URLs, headers & callSingle auth
            ├── logback-test.xml                            # Structured HTTP & framework logging
            ├── config/
            │   └── qa.properties                           # QA environment URLs, credentials & browser settings
            ├── schemas/                                    # Reusable Karate fuzzy JSON contract schemas
            └── features/
                ├── api/
                │   ├── common/                             # Reusable @ignore auth & account creation helpers
                │   ├── banking-e2e-chaining.feature        # E2E banking workflows, deposits, withdrawals & transfers
                │   └── banking-negative-security.feature   # Boundary 400 checks & JWT 401/500 security assertions
                └── ui/
                    └── parabank-ui.feature                 # @smoke, @regression & @negative UI scenarios
```

---

## Prerequisites

* **Java Development Kit (JDK) 25** installed and configured (`JAVA_HOME` / IntelliJ Project SDK set to **25**).
* **Apache Maven 3.9+** (or IntelliJ IDEA's bundled Maven runner).
* **Google Chrome** installed locally (Selenium 4 Manager automatically resolves the matching ChromeDriver binary).
* **Docker Desktop** *(optional — required only for running local SonarQube and OWASP ZAP scans)*.

---

## How to Run the Tests

### 1. Run the Karate API & Security Suite (9 Scenarios)
Executes parallel API chaining, fuzzy schema contract checks, data-driven boundary cases, and JWT negative security scenarios:

```bash
mvn test -Dtest=ApiKarateRunner -Dkarate.env=qa
```

### 2. Run the Selenium + Cucumber UI Suite
**Visible Browser Mode (Local Debugging):**
```bash
mvn test -Dtest=UiTestRunner -Denv=qa -Dheadless=false
```

**Headless Chrome Mode (CI/CD Execution):**
```bash
mvn test -Dtest=UiTestRunner -Denv=qa -Dheadless=true
```

**Filter by Cucumber Tags (e.g., Smoke Only):**
```bash
mvn test -Dtest=UiTestRunner -Denv=qa -Dheadless=true -Dcucumber.filter.tags="@smoke"
```

### 3. Run the Entire Unified Suite (API + UI)
```bash
mvn test -Dkarate.env=qa -Denv=qa -Dheadless=true
```

---

## Reports & Execution Diagnostics

After every execution, inspect the generated reports under `target/` and `docs/`:

* **Karate Native HTML Report:** `target/karate-reports/karate-summary.html`
* **Masterthought API Cucumber Dashboard:** `target/cucumber-api-reports/cucumber-html-reports/overview-features.html`
* **Cucumber UI HTML Report (with Failure Screenshots):** `target/cucumber-ui-reports/cucumber-ui.html`
* **Latest Run Markdown Diagnostics:** `docs/LATEST_RUN_DIAGNOSTICS.md` *(automatically overwritten on each run with a clean Pass/Fail summary table and stack traces for rapid triage)*

---

## CI/CD, Static Analysis & Security Scanning Boundaries

* **Jenkins Pipeline (`Jenkinsfile`):** Parameterized declarative pipeline supporting environment selection, headless browser execution, parallel API/UI stages, and HTML report publishing.
* **SonarQube (`docker-compose.yml`):** Start local static code analysis via `docker compose up -d sonarqube` (`http://localhost:9000`) to enforce code quality gates on test utilities and Page Objects.
* **OWASP ZAP Ethical Scanning Boundary:** Automated DAST scanning in `Jenkinsfile` is configured strictly against a local target (`http://127.0.0.1:8080`, such as a local OWASP Juice Shop or local ParaBank container) rather than running active security scans against Parasoft's public demo server.