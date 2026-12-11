# ParaBank Selenium 4 + Cucumber UI Suite: Deep Dive

This guide describes the UI automation code exactly as it exists in this workspace. The suite is a BDD/Page Object Model (POM) implementation: JUnit 5 starts Cucumber, Cucumber loads Gherkin and glue, hooks start and stop Selenium, Page Objects perform browser actions, and JUnit/Cucumber assertions validate behavior.

## Section 1: End-to-End Runtime Execution Flow

```text
Maven / Surefire
    |
    | -Denv=qa -Dheadless=true -Dcucumber.filter.tags="@smoke"
    | forked test JVM receives system properties
    v
UiTestRunner
    |
    | @Suite
    | @IncludeEngines("cucumber")
    | @SelectClasspathResource("features/ui")
    v
JUnit 5 Platform Suite discovers CucumberTestEngine
    |
    | cucumber.glue=com.qa.ui.steps
    | cucumber.plugin=pretty + cucumber.json + cucumber-ui.html
    v
Scan src/test/resources/features/ui/parabank-ui.feature
    |
    | matching feature/tag/scenario from Gherkin
    v
For each UI scenario
    |
    v
@Before Hook: Hooks.startBrowser()
    |
    | ConfigReader reads -Denv (or qa), loads config/<env>.properties
    | ConfigReader reads -Dheadless or qa.properties through system-property precedence
    | ChromeOptions adds headless/container flags when headless=true
    v
Selenium Manager resolves and starts ChromeDriver
    |
    | Selenium 4 sends W3C WebDriver protocol commands
    v
ThreadLocal<WebDriver> stores this worker's driver
    |
    v
Cucumber executes Gherkin step expressions
    |
    +--> @Given opens LoginPage
    +--> @When enters credentials / registers fallback if needed
    +--> @Then validates Accounts Overview or login error
    +--> @When navigates/open account
    +--> @Then validates numeric account ID
    v
ParaBankUiSteps delegates browser work to Page Objects
    |
    | LoginPage / AccountsOverviewPage / OpenNewAccountPage
    | each inherits BasePage and the 15-second WebDriverWait
    v
BasePage explicit waits
    |
    | waitForVisible: visibilityOfElementLocated
    | click: elementToBeClickable
    | type: clear + sendKeys
    | getText: visible text
    | async source dropdown: numberOfElementsToBeMoreThan
    v
@After Hook: Hooks.stopBrowser(scenario)
    |
    | if failed: TakesScreenshot(OutputType.BYTES)
    | attach PNG to Cucumber scenario
    v
quit() browser; ThreadLocal.remove()
    |
    v
Cucumber writes
    |
    +--> target/cucumber-ui-reports/cucumber.json
    +--> target/cucumber-ui-reports/cucumber-ui.html
```

The browser/session lifecycle is deliberately scenario-oriented: `@Before` creates one `ChromeDriver` and `@After` quits it after each scenario. `ThreadLocal<WebDriver>` keeps the session associated with the Cucumber worker thread, preventing one thread's browser from being accidentally reused by another. Step classes use JUnit assertions, while Page Objects return state or perform browser actions.

## Section 2: File-by-File & Line-by-Line Code Walkthrough

### 2.1 Maven project configuration

**File Path & Architectural Role:** `pom.xml`

Maven is the build and test orchestrator. It supplies Selenium 4, Cucumber, JUnit Platform Suite, Surefire, and report dependencies; sets Java 17; ensures test resources are copied without filtering; and forwards environment and browser/tag choices into the forked test JVM.

**Exact Source Code:**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>org.example</groupId>
    <artifactId>unified-qa-automation-suite</artifactId>
    <version>1.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <env>qa</env>
        <headless>false</headless>
        <karate.env>qa</karate.env>
        <karate.options></karate.options>
        <cucumber.filter.tags></cucumber.filter.tags>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.junit</groupId>
                <artifactId>junit-bom</artifactId>
                <version>5.11.4</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
            <groupId>io.karatelabs</groupId>
            <artifactId>karate-junit5</artifactId>
            <version>1.5.2</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.seleniumhq.selenium</groupId>
            <artifactId>selenium-java</artifactId>
            <version>4.54.0</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>io.cucumber</groupId>
            <artifactId>cucumber-java</artifactId>
            <version>7.20.1</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>io.cucumber</groupId>
            <artifactId>cucumber-junit-platform-engine</artifactId>
            <version>7.20.1</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.platform</groupId>
            <artifactId>junit-platform-suite</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>net.masterthought</groupId>
            <artifactId>cucumber-reporting</artifactId>
            <version>5.8.4</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <testResources>
            <testResource>
                <directory>src/test/resources</directory>
                <filtering>false</filtering>
            </testResource>
        </testResources>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.5.0</version>
                <configuration>
                    <includes>
                        <include>**/ApiKarateRunner.java</include>
                        <include>**/UiTestRunner.java</include>
                        <include>**/*Test.java</include>
                        <include>**/Test*.java</include>
                        <include>**/*Tests.java</include>
                        <include>**/*TestCase.java</include>
                    </includes>
                    <systemPropertyVariables>
                        <env>${env}</env>
                        <headless>${headless}</headless>
                        <karate.env>${karate.env}</karate.env>
                        <karate.options>${karate.options}</karate.options>
                        <cucumber.filter.tags>${cucumber.filter.tags}</cucumber.filter.tags>
                    </systemPropertyVariables>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.sonarsource.scanner.maven</groupId>
                <artifactId>sonar-maven-plugin</artifactId>
                <version>4.0.0.4121</version>
            </plugin>
        </plugins>
    </build>

</project>
```

**Line-by-Line / Block-by-Block Explanation:**

- `<?xml...?>` declares XML. The `<project>` namespace identifies Maven POM elements and the schema location allows IDE/XML tooling to validate structure.
- `<modelVersion>` selects POM model 4.0.0. `<groupId>`, `<artifactId>`, and `<version>` identify the project to Maven.
- `maven.compiler.release=17` tells the compiler to compile against Java 17 and prevents accidental use of newer APIs. `project.build.sourceEncoding=UTF-8` defines source/resource encoding.
- `<env>qa</env>` is the default environment key loaded by `ConfigReader`. `<headless>false</headless>` is the default browser mode. `<cucumber.filter.tags>` is the default tag-filter value passed to Cucumber.
- `junit-bom:5.11.4` is imported in dependency management so JUnit 5/Platform modules resolve consistently. The `<junit-platform-suite>` dependency omits a local version and inherits its managed platform version.
- `selenium-java:4.54.0` supplies the Selenium API and Chrome driver support used by `ChromeDriver`, `ChromeOptions`, page interactions, and screenshots.
- `cucumber-java:7.20.1` supplies Gherkin step annotations and Java glue support. `cucumber-junit-platform-engine:7.20.1` lets Cucumber execute under JUnit Platform. It is discovered because `UiTestRunner` uses `@Suite` and `@IncludeEngines("cucumber")`.
- `karate-junit5` and Masterthought remain in the shared POM because this is a unified suite.
- `testResources` points Maven at `src/test/resources`, and `filtering=false` copies Gherkin, properties, and JS/JSON literally instead of applying Maven token replacement.
- `<maven-surefire-plugin>` runs tests during Maven's test lifecycle. `<includes>` explicitly lets the API runner and UI runner execute, alongside conventional `*Test`, `Test*`, `*Tests`, and `*TestCase` patterns.
- `<systemPropertyVariables>` copies Maven properties to Surefire's forked JVM. `-Denv=stage` replaces the `<env>` default, `-Dheadless=true` replaces the headless default, and `-Dcucumber.filter.tags="@smoke"` reaches Cucumber. `karate.*` values remain available to the API suite.
- The compiler plugin controls Java test compilation. The Surefire version is pinned; the Sonar plugin provides the `sonar:sonar` goal.

**Top 2 Interview Questions:**

1. **Why does Surefire need to forward `env`, `headless`, and `cucumber.filter.tags`?**  
   The Maven process and test JVM are separate JVM processes. `systemPropertyVariables` makes CLI choices available to code and Cucumber inside the forked test JVM.
2. **Why disable resource filtering for test resources?**  
   Gherkin expressions and JavaScript/JSON syntax can contain characters Maven might interpret. Literal copying prevents build-time replacement from corrupting BDD/resources.

### 2.2 QA environment properties

**File Path & Architectural Role:** `src/test/resources/config/qa.properties` and `src/test/resources/config/*.properties`

This file is the QA environment property source for `ConfigReader`. It separates URLs, demo credentials, and waits from Java code. At present the only file under `src/test/resources/config/` is `qa.properties`.

**Exact Source Code:**

```properties
ui.base.url=https://parabank.parasoft.com/parabank/index.htm
default.username=john
default.password=demo
explicit.wait.seconds=15
```

**Line-by-Line / Block-by-Block Explanation:**

- `ui.base.url` is the browser entry page used by `LoginPage.open()`. The value includes `parabank/index.htm`.
- `default.username=john` supplies the public demo account's username.
- `default.password=demo` supplies the default demo password. The current default-login step reads this key through `ConfigReader`.
- `explicit.wait.seconds=15` is converted to `Duration` by `BasePage` and `OpenNewAccountPage`. One explicit wait budget is reused across page operations.
- There are no additional `src/test/resources/config/*.properties` files currently, so `-Denv=qa` loads this file and another environment name will fail unless that matching file is added.

**Top 2 Interview Questions:**

1. **Why keep environment values outside Java code?**  
   It avoids recompilation for URL/credential/wait changes and gives the framework environment-specific configuration.
2. **What happens if `-Denv=stage` is passed and no stage file exists?**  
   `ConfigReader` looks for `config/stage.properties` and throws an explicit `IllegalStateException` if the resource is missing.

### 2.3 Environment configuration utility

**File Path & Architectural Role:** `src/test/java/com/qa/common/ConfigReader.java`

`ConfigReader` centralizes environment selection and JVM-over-property precedence for UI and API Java code. It is static, thread-safe enough for read-only use after initialization, and avoids scattered file I/O.

**Exact Source Code:**

```java
package com.qa.common;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigReader {
    private static final Properties CONFIG = loadProperties();

    private ConfigReader() {
    }

    public static String getProperty(String key) {
        String systemValue = System.getProperty(key);
        if (systemValue != null) {
            return systemValue;
        }
        return CONFIG.getProperty(key);
    }

    public static String get(String key) {
        return getProperty(key);
    }

    public static String getProperty(String key, String defaultValue) {
        String value = getProperty(key);
        return value == null ? defaultValue : value;
    }

    public static int getIntProperty(String key) {
        return Integer.parseInt(getProperty(key));
    }

    private static Properties loadProperties() {
        String environment = System.getProperty("env");
        if (environment == null || environment.isBlank()) {
            environment = "qa";
        }
        String resource = "config/" + environment + ".properties";
        Properties properties = new Properties();

        try (InputStream input = ConfigReader.class.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Configuration resource not found: " + resource);
            }
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load configuration resource: " + resource, e);
        }
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `package com.qa.common` puts the utility in the shared framework package. `IOException`, `InputStream`, and `Properties` provide resource loading.
- `public final class` prevents subclassing. `CONFIG` is loaded once during class initialization and is retained for later lookups.
- The private constructor prevents object construction because all behavior is static.
- `getProperty(String key)` checks `System.getProperty(key)` first, then `CONFIG`. This means CLI `-Ddefault.username=...` would override `qa.properties`.
- `get(String key)` is a short alias and is used by `DriverFactory` for `headless` and by the step fallback for credentials.
- `getProperty(key, defaultValue)` resolves a key and falls back if it is absent. Empty values are not automatically replaced.
- `getIntProperty` parses a string into `int`; malformed or missing values fail loudly instead of silently using an estimated timeout.
- `loadProperties` reads `-Denv`; if absent or blank it chooses `qa`. It builds `config/<environment>.properties` and uses the class loader to find it on the test classpath.
- `try-with-resources` closes the stream automatically. Missing resources throw an explicit `IllegalStateException`; I/O failures preserve `IOException` as the cause.

**Top 2 Interview Questions:**

1. **What is the exact override precedence?**  
   JVM `-D` properties first, properties file second. The environment file is selected first using `-Denv`.
2. **Why load static config at class initialization?**  
   Configuration is stable for the JVM run, so one immutable read avoids repeated disk/classpath reads.

### 2.4 Thread-local browser manager

**File Path & Architectural Role:** `src/test/java/com/qa/ui/base/DriverFactory.java`

This factory owns creation and removal of Selenium `WebDriver` instances. `ThreadLocal<WebDriver>` provides one driver per worker thread, while `ChromeOptions` and Selenium Manager handle headless/container startup.

**Exact Source Code:**

```java
package com.qa.ui.base;

import com.qa.common.ConfigReader;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

public final class DriverFactory {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverFactory() {
    }

    public static WebDriver initDriver() {
        quitDriver();

        ChromeOptions options = new ChromeOptions();
        if ("true".equalsIgnoreCase(ConfigReader.get("headless"))) {
            options.addArguments(
                    "--headless=new",
                    "--window-size=1920,1080",
                    "--no-sandbox",
                    "--disable-dev-shm-usage"
            );
        }

        WebDriver driver = new ChromeDriver(options);
        DRIVER.set(driver);
        return driver;
    }

    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("WebDriver is not initialized for this thread");
        }
        return driver;
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER.remove();
            }
        }
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `ThreadLocal<WebDriver>` creates thread-specific storage. The static variable never directly represents only one global browser; each Cucumber worker thread has its own value.
- `quitDriver()` at the start of `initDriver()` is defensive cleanup. It prevents orphaning an existing session if a hook unexpectedly starts twice on the same thread.
- `ChromeOptions` adds browser launch settings. `--headless=new` uses modern Chrome headless mode with a real browser rendering pipeline. `--window-size=1920,1080` gives the page a deterministic viewport.
- `--no-sandbox` disables Chrome's sandbox, commonly used for container/Jenkins environments with restricted kernel privileges. `--disable-dev-shm-usage` avoids `/dev/shm` capacity issues in containers by instructing Chrome to use fallback shared-memory behavior.
- `new ChromeDriver(options)` starts Chrome. Selenium 4's built-in Selenium Manager attempts to discover or provision a matching driver, then Selenium communicates with it using the W3C WebDriver protocol.
- `DRIVER.set(driver)` associates the session with the current thread. `getDriver()` retrieves it or throws if hooks/setup have not initialized it.
- `quitDriver()` gets the thread's driver and calls `quit()`, closing browser windows and ending the WebDriver session. Removal happens in `finally`, even if `quit()` throws.

**Top 2 Interview Questions:**

1. **Why `ThreadLocal` instead of a static `WebDriver`?**  
   A static field would create shared mutable state and cross-scenario interference. ThreadLocal supports separate sessions for parallel worker threads.
2. **How does Selenium Manager fit Selenium 4?**  
   It removes the normal need for manually downloaded ChromeDriver binaries by resolving a compatible browser driver before the W3C WebDriver session starts.

### 2.5 Base page and explicit waits

**File Path & Architectural Role:** `src/test/java/com/qa/ui/pages/BasePage.java`

`BasePage` is the POM foundation: every concrete page stores the same WebDriver and uses one explicit `WebDriverWait` configured from `explicit.wait.seconds`. It centralizes visibility, clickability, typing, and text retrieval.

**Exact Source Code:**

```java
package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public abstract class BasePage {
    protected final WebDriver driver;
    private final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(ConfigReader.getIntProperty("explicit.wait.seconds"))
        );
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void click(By locator) {
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }

    protected void type(By locator, String text) {
        WebElement element = waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return waitForVisible(locator).getText().trim();
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `BasePage` is abstract because it is a reusable base rather than a standalone browser page. The package and Selenium imports supply locators, elements, and waits.
- `protected final WebDriver driver` gives concrete page objects direct access without exposing it publicly.
- The private wait object is configured to poll a condition until the timeout from `explicit.wait.seconds`, currently 15. It is an explicit wait, not an implicit wait.
- `waitForVisible` waits for `visibilityOfElementLocated(By)`, then returns the resolved `WebElement`. Visibility means a rendered element with a positive area in the browser.
- `click` waits for `elementToBeClickable`, which checks visibility and enabled/input readiness, then invokes Selenium's native click.
- `type` waits for visibility, clears existing text, and sends the new text. It avoids stale fixed sleeps.
- `getText` waits for visibility and trims surrounding whitespace from `getText()`.
- The suite does not configure a global implicit wait. Mixing implicit waits and `WebDriverWait` can create unpredictable timeout/polling behavior, so the code relies on explicit conditions.

**Top 2 Interview Questions:**

1. **Why explicit waits instead of `Thread.sleep` or implicit waits?**  
   They synchronize with observable browser state and expose meaningful conditions. Sleep adds fixed latency and implicit waits affect every find call without action-specific semantics.
2. **Why keep assertions out of `BasePage`?**  
   Page Objects should expose UI state/actions. Glue or test assertions decide pass/fail and business meaning.

### 2.6 Page Objects

**File Path & Architectural Role:** `src/test/java/com/qa/ui/pages/`

The concrete Page Objects implement POM: locators and page behavior stay inside page classes, while glue coordinates them and asserts outcomes.

#### `src/test/java/com/qa/ui/pages/LoginPage.java`

**Exact Source Code:**

```java
package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {
    private static final By USERNAME = By.cssSelector("input[name='username']");
    private static final By PASSWORD = By.cssSelector("input[name='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("input[value='Log In']");
    private static final By ERROR_MESSAGE = By.cssSelector(".error");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        driver.get(ConfigReader.getProperty("ui.base.url"));
    }

    public void loginAs(String user, String pass) {
        type(USERNAME, user);
        type(PASSWORD, pass);
        click(LOGIN_BUTTON);
    }

    public String getErrorMessage() {
        return getText(ERROR_MESSAGE);
    }

    public boolean isLoginErrorDisplayed() {
        return !driver.findElements(By.cssSelector("#rightPanel p.error")).isEmpty()
                && driver.findElement(By.cssSelector("#rightPanel p.error")).isDisplayed();
    }

    public void registerAndNavigateToOverview(String username, String password) {
        click(By.linkText("Register"));
        type(By.id("customer.firstName"), "John");
        type(By.id("customer.lastName"), "Doe");
        type(By.id("customer.address.street"), "100 Main St");
        type(By.id("customer.address.city"), "Austin");
        type(By.id("customer.address.state"), "TX");
        type(By.id("customer.address.zipCode"), "78701");
        type(By.id("customer.phoneNumber"), "5551234567");
        type(By.id("customer.ssn"), "123-45-6789");
        type(By.id("customer.username"), username);
        type(By.id("customer.password"), password);
        type(By.id("repeatedPassword"), password);
        click(By.cssSelector("input[value='Register']"));

        // ParaBank auto-logs in after registration on a Welcome screen;
        // click Accounts Overview so #showOverview loads for the next step.
        click(By.linkText("Accounts Overview"));
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `USERNAME`, `PASSWORD`, and `LOGIN_BUTTON` use CSS attribute selectors. `ERROR_MESSAGE` uses `.error`, a CSS class selector.
- `open()` calls `driver.get(...)`; the URL is resolved through `ConfigReader`, allowing `-Dui.base.url` to override the properties file.
- `loginAs` types username/password and waits for the submit control to be clickable before clicking.
- `getErrorMessage` waits for the visible `.error` and returns trimmed text.
- `isLoginErrorDisplayed()` checks the login failure marker in `#rightPanel p.error` before reading it, which avoids `NoSuchElementException` if no error is present.
- `registerAndNavigateToOverview` is a live-server fallback: it opens the Register link, fills form fields using stable IDs, submits, then follows Accounts Overview because ParaBank registers and signs in the new customer.
- It uses `By.id` for form fields and `By.linkText`/CSS for links/buttons.
- The comment explains the post-registration Welcome-page behavior and why the code navigates to Accounts Overview.

**Top 2 Interview Questions:**

1. **Why is locator strategy mixed in this file?**  
   Each control is located by the most stable available strategy: IDs for unique form fields and CSS when attributes/classes are the stable contract.
2. **Why does the fallback registration exist in the page object rather than step code?**  
   It is reusable UI behavior belonging to login/navigation, and the step remains responsible for deciding whether to call it.

#### `src/test/java/com/qa/ui/pages/AccountsOverviewPage.java`

**Exact Source Code:**

```java
package com.qa.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class AccountsOverviewPage extends BasePage {
    private static final By OVERVIEW_TITLE = By.cssSelector("#showOverview h1.title");
    private static final By PRIMARY_ACCOUNT_NUMBER = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(1) a");
    private static final By PRIMARY_ACCOUNT_BALANCE = By.cssSelector("#accountTable tbody tr:nth-child(1) td:nth-child(2)");
    private static final By OPEN_NEW_ACCOUNT_LINK = By.linkText("Open New Account");

    public AccountsOverviewPage(WebDriver driver) {
        super(driver);
    }

    public boolean isDisplayed() {
        return "Accounts Overview".equalsIgnoreCase(getText(OVERVIEW_TITLE));
    }

    public String getPrimaryAccountNumber() {
        return getText(PRIMARY_ACCOUNT_NUMBER);
    }

    public String getPrimaryAccountBalance() {
        return getText(PRIMARY_ACCOUNT_BALANCE);
    }

    public void openNewAccount() {
        click(OPEN_NEW_ACCOUNT_LINK);
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `OVERVIEW_TITLE` is a CSS descendant selector: `#showOverview h1.title` targets the H1 with class `title` under the overview container.
- `PRIMARY_ACCOUNT_NUMBER` and `PRIMARY_ACCOUNT_BALANCE` use `#accountTable`, `tbody`, `tr:nth-child(1)`, and column selectors to identify the first account row.
- `OPEN_NEW_ACCOUNT_LINK` uses `By.linkText`, matching the exact visible link text.
- `isDisplayed()` gets visible trimmed title text and compares it case-insensitively to `Accounts Overview`.
- `getPrimaryAccountNumber()` and balance return visible table text for downstream verification and source-account selection.
- `openNewAccount()` waits for the link to become clickable, then navigates to the open-account page.

**Top 2 Interview Questions:**

1. **Why read the primary account number from the page rather than using hardcoded data?**  
   Live ParaBank account IDs are dynamic. Reading the first row makes the UI flow data-driven and resilient.
2. **Could `tbody` locator assumptions be too brittle?**  
   Yes. Stable application/DOM contracts or accessibility attributes would be preferable, but this code uses an existing table structure and a first-row CSS selector.

#### `src/test/java/com/qa/ui/pages/OpenNewAccountPage.java`

**Exact Source Code:**

```java
package com.qa.ui.pages;

import com.qa.common.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class OpenNewAccountPage extends BasePage {
    private static final By ACCOUNT_TYPE = By.id("type");
    private static final By SOURCE_ACCOUNT = By.id("fromAccountId");
    private static final By OPEN_ACCOUNT_BUTTON = By.cssSelector("input[value='Open New Account']");
    private static final By NEW_ACCOUNT_ID = By.id("newAccountId");
    private static final By SOURCE_ACCOUNT_OPTIONS = By.cssSelector("#fromAccountId option");
    private final WebDriverWait wait;

    public OpenNewAccountPage(WebDriver driver) {
        super(driver);
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(ConfigReader.getIntProperty("explicit.wait.seconds"))
        );
    }

    public void openAccount(String accountType, String sourceAccountId) {
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(ACCOUNT_TYPE)))
                .selectByVisibleText(accountType.toUpperCase());

        wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(SOURCE_ACCOUNT_OPTIONS, 0));
        Select sourceAccountDropdown = new Select(wait.until(
                ExpectedConditions.visibilityOfElementLocated(SOURCE_ACCOUNT)
        ));
        List<WebElement> options = sourceAccountDropdown.getOptions();
        boolean sourceAccountExists = sourceAccountId != null
                && !sourceAccountId.isBlank()
                && options.stream().anyMatch(option -> sourceAccountId.equals(option.getAttribute("value")));
        if (sourceAccountExists) {
            sourceAccountDropdown.selectByValue(sourceAccountId);
        } else {
            sourceAccountDropdown.selectByIndex(0);
        }

        click(OPEN_ACCOUNT_BUTTON);
        wait.until(ExpectedConditions.visibilityOfElementLocated(NEW_ACCOUNT_ID));
        wait.until(driver -> driver.findElement(NEW_ACCOUNT_ID).getText().trim().matches("\\d+"));
    }

    public String getNewAccountId() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(NEW_ACCOUNT_ID)).getText().trim();
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `ACCOUNT_TYPE` locates `#type`; `SOURCE_ACCOUNT` locates `#fromAccountId`; buttons/results use CSS/ID.
- This page has its own `WebDriverWait` because it needs conditions beyond inherited helpers. It uses the same 15-second configuration.
- Visibility of `#type` is checked before wrapping it in Selenium's `Select`. `selectByVisibleText(accountType.toUpperCase())` works with `SAVINGS` or `CHECKING`.
- `numberOfElementsToBeMoreThan(..., 0)` waits until at least one async source-account option exists.
- The source dropdown is then explicitly waited for visibility and wrapped in `Select`.
- `getOptions()` returns live `<option>` elements. The stream compares each option's `value` attribute to the captured account ID.
- If a nonblank captured ID exists, `selectByValue` chooses it. Otherwise `selectByIndex(0)` picks the first valid live option.
- `click(OPEN_ACCOUNT_BUTTON)` waits for clickability before submitting.
- The result ID waits for visibility and then for text matching `\d+`, avoiding return of a stale/empty placeholder.
- `getNewAccountId` repeats visibility and trimming so glue can perform its numeric assertion.

**Top 2 Interview Questions:**

1. **How does this page avoid hardcoded account IDs?**  
   It validates a dynamically captured account ID against live options, then falls back to option index zero.
2. **Why wait for option count before constructing `Select`?**  
   ParaBank loads the source-account options asynchronously. Waiting for at least one option prevents a premature/no-option lookup.

### 2.7 Cucumber hooks

**File Path & Architectural Role:** `src/test/java/com/qa/ui/steps/Hooks.java`

Hooks belong to the infrastructure/glue layer. They establish browser lifecycle around every scenario and attach screenshots for failed scenarios without placing lifecycle code in Page Objects.

**Exact Source Code:**

```java
package com.qa.ui.steps;

import com.qa.ui.base.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

public class Hooks {
    @Before
    public void startBrowser() {
        DriverFactory.initDriver();
    }

    @After
    public void stopBrowser(Scenario scenario) {
        try {
            if (scenario.isFailed()) {
                byte[] screenshot = ((TakesScreenshot) DriverFactory.getDriver()).getScreenshotAs(OutputType.BYTES);
                scenario.attach(screenshot, "image/png", "Failed scenario screenshot");
            }
        } finally {
            DriverFactory.quitDriver();
        }
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `@Before` means Cucumber calls `startBrowser()` before each matched scenario. It initializes Chrome through `DriverFactory.initDriver()`.
- `@After` receives Cucumber's `Scenario` object for the scenario currently finishing.
- `scenario.isFailed()` is checked only after scenario execution. This screenshot policy does not capture passing scenarios.
- `TakesScreenshot` is implemented by ChromeDriver in this design. The cast obtains the screenshot capability from the thread's `WebDriver`.
- `getScreenshotAs(OutputType.BYTES)` returns PNG data as a byte array, suitable for Cucumber attachment.
- `scenario.attach(..., "image/png", "Failed scenario screenshot")` embeds it in Cucumber report data with an attachment name.
- `try/finally` ensures browser cleanup even if screenshot capture throws or scenario attachment fails. `quitDriver()` is always the final cleanup.

**Top 2 Interview Questions:**

1. **Why attach only failed screenshots?**  
   Passing scenario artifacts add noise and report size. On failure, a screenshot supplies high-value diagnosis.
2. **Why `finally` around screenshot and quit?**  
   Browser cleanup must execute regardless of attachment/screenshot exceptions, preventing session leaks.

### 2.8 Cucumber glue / step definitions

**File Path & Architectural Role:** `src/test/java/com/qa/ui/steps/ParaBankUiSteps.java`

This glue maps Gherkin text to Java methods. It coordinates Page Objects and holds JUnit assertions. Page Objects perform browser operations and expose state; glue verifies expected behavior.

**Exact Source Code:**

```java
package com.qa.ui.steps;

import com.qa.common.ConfigReader;
import com.qa.ui.base.DriverFactory;
import com.qa.ui.pages.AccountsOverviewPage;
import com.qa.ui.pages.LoginPage;
import com.qa.ui.pages.OpenNewAccountPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;

public class ParaBankUiSteps {
    private LoginPage loginPage;
    private AccountsOverviewPage accountsOverviewPage;
    private OpenNewAccountPage openNewAccountPage;

    @Given("the user opens the ParaBank login page")
    public void openLoginPage() {
        loginPage = new LoginPage(DriverFactory.getDriver());
        loginPage.open();
    }

    @When("the user logs in with username {string} and password {string}")
    public void loginWithCredentials(String username, String password) {
        loginPage.loginAs(username, password);
    }

    @Then("the Accounts Overview page is displayed with a primary account")
    public void verifyAccountsOverview() {
        accountsOverviewPage = new AccountsOverviewPage(DriverFactory.getDriver());
        Assertions.assertTrue(accountsOverviewPage.isDisplayed(), "Accounts Overview should be displayed");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountNumber().isBlank(), "Primary account number should be visible");
        Assertions.assertFalse(accountsOverviewPage.getPrimaryAccountBalance().isBlank(), "Primary account balance should be visible");
    }

    @When("the user opens a new {word} account")
    public void openNewAccount(String accountType) {
        String sourceAccountId = accountsOverviewPage.getPrimaryAccountNumber();
        accountsOverviewPage.openNewAccount();
        openNewAccountPage = new OpenNewAccountPage(DriverFactory.getDriver());
        openNewAccountPage.openAccount(accountType, sourceAccountId);
    }

    @Then("a numeric new account ID is displayed")
    public void verifyNewAccountId() {
        Assertions.assertTrue(
                openNewAccountPage.getNewAccountId().matches("\\d+"),
                "The newly created account ID should be numeric"
        );
    }

    @Then("the ParaBank login error message is displayed")
    public void verifyLoginError() {
        Assertions.assertFalse(loginPage.getErrorMessage().isBlank(), "Login error message should be displayed");
    }

    @When("the user logs in with the default credentials")
    public void loginWithDefaultCredentials() {
        String username = ConfigReader.get("default.username");
        String password = ConfigReader.get("default.password");
        loginPage.loginAs(username, password);

        if (loginPage.isLoginErrorDisplayed()) {
            String freshUser = "qauser_" + System.currentTimeMillis();
            loginPage.registerAndNavigateToOverview(freshUser, password);
        }
    }
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `@Given` opens the login page and stores a `LoginPage` instance tied to `DriverFactory.getDriver()`.
- `@When` with `{string}` captures two Cucumber parameters for invalid-credential testing and delegates to `loginAs`.
- `verifyAccountsOverview` creates an Accounts Overview Page Object and uses JUnit assertions for title, account number, and balance.
- `openNewAccount` reads the primary account ID before navigation, creates the Open New Account Page Object, and passes the dynamic ID plus account type.
- `@Then` uses `matches("\\d+")` to require only digits for the newly created account ID.
- `verifyLoginError` asserts that the `.error` text is not blank.
- The default-login step resolves credentials through `ConfigReader`, so system properties override `qa.properties`.
- If default login fails, `isLoginErrorDisplayed` triggers registration. A unique timestamp username avoids repeated reuse; password and registration details are filled by the Page Object, which then navigates to Accounts Overview.

**Top 2 Interview Questions:**

1. **How do assertions stay separated from Page Objects?**  
   Page Objects expose state/actions; glue creates JUnit assertions and reports Cucumber pass/fail.
2. **Why register a fresh account if default login fails?**  
   It makes a live demo account flow resilient to state changes such as password/account reset while retaining the invalid-credential negative scenario.

### 2.9 UI Gherkin feature

**File Path & Architectural Role:** `src/test/resources/features/ui/parabank-ui.feature`

This is the executable behavior specification. It describes end-user intent, tags scenarios for filtering, and binds plain-English steps to Java glue.

**Exact Source Code:**

```gherkin
@ui
Feature: ParaBank user interface

  @smoke
  Scenario: Sign in, review accounts, and open a savings account
    Given the user opens the ParaBank login page
    When the user logs in with the default credentials
    Then the Accounts Overview page is displayed with a primary account
    When the user opens a new SAVINGS account
    Then a numeric new account ID is displayed

  @negative
  Scenario: Invalid credentials show a login error
    Given the user opens the ParaBank login page
    When the user logs in with username "invalid-user" and password "invalid-password"
    Then the ParaBank login error message is displayed
```

**Line-by-Line / Block-by-Block Explanation:**

- `@ui` labels the entire feature. `Feature:` names it for Cucumber reports.
- `@smoke` marks the happy-path UI workflow. It opens login, authenticates, validates overview, opens SAVINGS, and validates a numeric ID.
- `Given` has setup semantics but Cucumber invokes any step based on matching text, so annotation order is primarily readability.
- `@When` step text maps to glue with no parameters for default credentials or `{string}` parameters for explicit credentials.
- `@Then` verifies visible state and ID format.
- `@negative` labels invalid credentials and is filterable separately from smoke.
- `-Dcucumber.filter.tags="@smoke"` narrows execution to matching scenarios. The Gherkin text itself remains independent of Java implementation.

**Top 2 Interview Questions:**

1. **Why is Gherkin useful if it adds extra glue code?**  
   It documents behavior in domain language and lets shared steps be reused; it should describe behavior, not implementation details.
2. **How are quoted credentials passed to Java?**  
   Cucumber `{string}` captures `invalid-user` and `invalid-password` and passes them to `loginWithCredentials`.

### 2.10 JUnit 5 Platform Suite runner

**File Path & Architectural Role:** `src/test/java/com/qa/ui/runners/UiTestRunner.java`

This is the JUnit 5 suite entry point. It enables the Cucumber engine, selects UI resources, binds the glue package, and defines report plugins.

**Exact Source Code:**

```java
package com.qa.ui.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/ui")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.qa.ui.steps")
@ConfigurationParameter(
        key = PLUGIN_PROPERTY_NAME,
        value = "pretty, json:target/cucumber-ui-reports/cucumber.json, html:target/cucumber-ui-reports/cucumber-ui.html"
)
public class UiTestRunner {
}
```

**Line-by-Line / Block-by-Block Explanation:**

- `@Suite` marks this class as a JUnit Platform suite container. Surefire discovery includes this class through `**/UiTestRunner.java`.
- `@IncludeEngines("cucumber")` instructs Platform to include CucumberTestEngine rather than run a regular JUnit test method.
- `@SelectClasspathResource("features/ui")` tells Cucumber to discover features on the test classpath under `features/ui`.
- `GLUE_PROPERTY_NAME` is a Cucumber constant for `cucumber.glue`; the value `com.qa.ui.steps` includes `Hooks` and `ParaBankUiSteps`.
- `PLUGIN_PROPERTY_NAME` is a Cucumber constant for `cucumber.plugin`. The plugin string has four parts: pretty console output plus JSON and HTML report destinations.
- `target/cucumber-ui-reports/cucumber.json` is machine-readable scenario result data. `target/cucumber-ui-reports/cucumber-ui.html` is the human-readable Cucumber HTML report.
- The empty class body is normal: suite annotations contain the execution configuration.

**Top 2 Interview Questions:**

1. **How does Surefire find Cucumber through JUnit Suite?**  
   Surefire discovers the suite class; JUnit Platform loads `@Suite` and `@IncludeEngines("cucumber")`; CucumberTestEngine loads the selected feature resources and glue.
2. **What is the benefit of JSON plus HTML plugins?**  
   JSON supports machine processing/integrations, while HTML gives a visual pass/fail report with attachments and scenario details.

## Section 3: Quick Reference Cheat Sheet

| Selenium/Cucumber/POM item | Exact purpose in this suite | File/location |
|---|---|---|
| `ThreadLocal<WebDriver>` | Keeps one browser/session per worker thread to prevent cross-thread interference. | `src/test/java/com/qa/ui/base/DriverFactory.java` |
| `ChromeOptions` | Defines Chrome launch settings. | `DriverFactory.java` |
| `--headless=new` | Runs modern Chrome headless. | `DriverFactory.java` |
| `--window-size=1920,1080` | Sets a deterministic browser viewport. | `DriverFactory.java` |
| `--no-sandbox` | Container/Jenkins sandbox compatibility flag. | `DriverFactory.java` |
| `--disable-dev-shm-usage` | Avoids container `/dev/shm` pressure. | `DriverFactory.java` |
| Selenium Manager | Resolves/provisions a compatible driver and opens a W3C WebDriver session. | `new ChromeDriver(options)` in `DriverFactory.java` |
| `WebDriverWait` | Polls explicit conditions for up to `explicit.wait.seconds`. | `BasePage.java`, `OpenNewAccountPage.java` |
| `Duration.ofSeconds(...)` | Converts configured wait seconds to a Java duration. | `BasePage.java`, `OpenNewAccountPage.java` |
| `ExpectedConditions.visibilityOfElementLocated` | Waits for visible rendering. | `BasePage.java`, `OpenNewAccountPage.java` |
| `ExpectedConditions.elementToBeClickable` | Waits for visibility plus enabled/click-ready state. | `BasePage.java` |
| `numberOfElementsToBeMoreThan` | Waits until one or more async source-account options exist. | `OpenNewAccountPage.java` |
| Implicit/explicit waits | This suite uses explicit waits only; implicit waits are not mixed in. | `BasePage.java` |
| `By.id` | Stable ID locators for form/account controls. | Page Object classes |
| `By.cssSelector` | Attribute, class, descendant, and table selectors. | `LoginPage`, `AccountsOverviewPage`, `OpenNewAccountPage` |
| `By.linkText` | Exact visible link text such as Register and Open New Account. | `LoginPage.java`, `AccountsOverviewPage.java` |
| `By.name` | Requested form-style locator, though the actual login locators use CSS attribute selectors. | Login implementation in `LoginPage.java` uses `cssSelector("input[name='...']")` |
| `Select` | Selenium API for native dropdown operations. | `OpenNewAccountPage.java` |
| `selectByVisibleText` | Selects account type text `SAVINGS`/`CHECKING`. | `OpenNewAccountPage.java` |
| `selectByValue` | Selects a live account option whose `value` equals the captured account ID. | `OpenNewAccountPage.java` |
| `selectByIndex(0)` | Falls back to the first valid source-account option. | `OpenNewAccountPage.java` |
| `@Before` | Initializes one browser before each scenario. | `Hooks.java` |
| `@After` | Captures optional screenshot and always quits the browser. | `Hooks.java` |
| `TakesScreenshot` | Provides screenshot capability from ChromeDriver. | `Hooks.java` |
| `OutputType.BYTES` | Returns screenshot PNG bytes for Cucumber attachment. | `Hooks.java` |
| `scenario.attach(...)` | Adds the PNG to Cucumber report output. | `Hooks.java` |
| `@Given` | Maps setup/narrative step text to Java. | `ParaBankUiSteps.java` |
| `@When` | Maps user action steps to Java. | `ParaBankUiSteps.java` |
| `@Then` | Maps observable result steps and JUnit assertions. | `ParaBankUiSteps.java` |
| `{string}` | Captures quoted Gherkin parameters as Java `String`. | Invalid login step in `ParaBankUiSteps.java` |
| `{word}` | Captures `SAVINGS`/`CHECKING` as a Java `String`. | Open-account step in `ParaBankUiSteps.java` |
| `JUnit Assertions` | Performs pass/fail checks in glue; Page Objects avoid assertions. | `ParaBankUiSteps.java` |
| `@Suite` | Declares the JUnit Platform suite container. | `UiTestRunner.java` |
| `@IncludeEngines("cucumber")` | Enables CucumberTestEngine. | `UiTestRunner.java` |
| `@SelectClasspathResource("features/ui")` | Selects Gherkin resources. | `UiTestRunner.java` |
| `cucumber.glue` | Tells Cucumber where hooks/glue live. | `UiTestRunner.java` |
| `cucumber.plugin` | Creates pretty, JSON, and HTML UI reports. | `UiTestRunner.java` |
| `-Denv=qa` | Loads `config/qa.properties`; JVM property overrides environment file. | POM forwarding + `ConfigReader.java` |
| `-Dheadless=true` | Enables headless Chrome flags in `DriverFactory`. | POM forwarding + `DriverFactory.java` |
| `-Dcucumber.filter.tags="@smoke"` | Filters UI scenarios in CucumberPlatform execution. | POM forwarding + `UiTestRunner.java` |
| `target/cucumber-ui-reports/cucumber.json` | Machine-readable UI Cucumber results. | `UiTestRunner.java` plugin |
| `target/cucumber-ui-reports/cucumber-ui.html` | Human-readable UI report. | `UiTestRunner.java` plugin |

**Five-minute interview summary**

Remember the chain: Maven Surefire forks a JVM, JUnit Suite starts Cucumber, `@Before` creates a thread-local Chrome session, glue coordinates Page Objects, BasePage/explicit waits synchronize browser operations, `@After` captures failures and quits, and Cucumber writes JSON/HTML. The senior-level tradeoff is clear: dynamic live account data and explicit conditions improve stability, while the fallback registration should be described as current live-demo resilience rather than a substitute for deterministic test data.
