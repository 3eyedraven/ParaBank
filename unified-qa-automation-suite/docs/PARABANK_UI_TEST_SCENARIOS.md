# ParaBank UI Exploratory Test Scenarios

## Scope and live exploration notes

Exploration was performed on `https://parabank.parasoft.com/parabank/index.htm` against the live public demo UI. Registration was attempted, but the service reported that the selected usernames already existed. The walkthrough continued by logging in with the published demo credentials `john` / `demo`.

The authenticated workflows were inspected through the live DOM. One SAVINGS account was opened from an account with sufficient funds; the page displayed an “Account Opened!” confirmation and a new account number. A $1 transfer between two demo accounts returned “Transfer Complete!” with the source and destination accounts. Find Transactions by amount returned a transaction result. Bill Pay's empty-form validation was triggered and its required-field messages were recorded. Update Contact Info was inspected but not submitted, to avoid changing the demo user's profile. No Admin Page or database clean/initialize action was opened or used.

The account creation and transfer above changed the public demo account state. Re-run scenarios against an isolated/resettable test environment when deterministic balances are required.

## Home/login page: visible links and controls

These are the visible links/buttons observed on the unauthenticated home page. Header and footer repeat some links.

| Page area | Visible link/control | Observed destination or DOM |
|---|---|---|
| Header logo | ParaBank logo | `/parabank/index.htm` |
| Header logo | Unlabeled image link | `/parabank/admin.htm` (do not use for testing; Admin controls are out of scope) |
| Header “Solutions” | About Us | `/parabank/about.htm` |
| Header “Solutions” | Services | `/parabank/services.htm` |
| Header “Solutions” | Products | `http://www.parasoft.com/jsp/products.jsp` |
| Header “Solutions” | Locations | `http://www.parasoft.com/jsp/pr/contacts.jsp` |
| Header “Solutions” | Admin Page | `/parabank/admin.htm` (do not use for testing) |
| Header secondary navigation | home, about, contact | `/parabank/index.htm`, `/parabank/about.htm`, `/parabank/contact.htm` |
| Customer Login | Forgot login info? | `/parabank/lookup.htm` |
| Customer Login | Register | `/parabank/register.htm` |
| Customer Login form | Username textbox | `input[name='username']` |
| Customer Login form | Password textbox | `input[name='password']` |
| Customer Login form | Log In submit | `input[type='submit'][value='Log In']` |
| ATM Services promo | Withdraw Funds, Transfer Funds, Check Balances, Make Deposits | Links lead to the ParaBank service WSDL URL (`/parabank/services/ParaBank?...`) |
| Online Services promo | Bill Pay, Account History, Transfer Funds | Links lead to the bank service WADL URL (`/parabank/services/bank?...`) |
| Promo/news | Read More; news links “ParaBank Is Now Re-Opened”, “New! Online Bill Pay”, “New! Online Account Transfers”; another Read More | Services and news pages |
| Footer | Home, About Us, Services, Products, Locations, Site Map, Contact Us, www.parasoft.com | Site pages or external Parasoft site |

The header/sidebar menu is rendered as anchors, rather than `<button>` elements. The only visible home-page form button is the Log In submit input. Register is a link, not a submit button.

The registration form was also inspected. It exposes text/password inputs with IDs and names `customer.firstName`, `customer.lastName`, `customer.address.street`, `customer.address.city`, `customer.address.state`, `customer.address.zipCode`, `customer.phoneNumber`, `customer.ssn`, `customer.username`, `customer.password`, and `repeatedPassword`, plus an `input[value='Register']` submit. Duplicate username validation appeared beside the username field.

## UI Test Case Matrix

“Observed” identifies outcomes exercised or directly inspected during this walkthrough. “Recommended” identifies useful automation scenarios whose expected behavior should be confirmed in a controlled environment before treating it as a live-server contract.

| Test ID | Module | Scenario Title | Type: Smoke/Functional/Negative/Boundary | Preconditions | Steps | Expected Result |
|---|---|---|---|---|---|---|
| PB-LOGIN-001 | Login | Sign in with valid demo credentials | Smoke | Logged out; demo account available | 1. Open `/parabank/index.htm`. 2. Enter `john` and `demo`. 3. Click Log In. | Observed: navigates to `/parabank/overview.htm`; welcome text shows John Smith and Account Services links are visible. |
| PB-LOGIN-002 | Login | Reject invalid credentials | Negative | Logged out | 1. Open home page. 2. Enter an invalid username/password. 3. Click Log In. | Expected: login page remains and an error message is visible. Verify exact live message instead of hard-coding text if the demo server changes. |
| PB-LOGIN-003 | Registration | Reject duplicate username | Negative | Logged out; username already exists | 1. Open Register. 2. Complete required customer fields. 3. Submit an existing username. | Observed: “This username already exists.” appears alongside username. Password and confirmation were cleared after submission in the observed registration attempt. |
| PB-REGISTER-001 | Registration | Register a fresh customer | Functional | Logged out; unique username available | 1. Open Register. 2. Fill first/last name, address, city, state, ZIP, phone, SSN, username, password, and confirmation. 3. Submit. | Recommended: account creation succeeds or field-level validation identifies invalid/missing values; confirm subsequent login/welcome flow. A fresh registration did not succeed in this exploratory attempt because selected usernames were already present. |
| PB-ACCOUNTS-001 | Accounts Overview | Display account list and balances | Smoke | Authenticated | 1. Click Accounts Overview. 2. Read the account table. | Observed: heading “Accounts Overview”; `#accountTable` has Account, Balance*, and Available Amount columns; account numbers link to activity pages; total row is present. |
| PB-ACCOUNTS-002 | Accounts Overview | Open account activity from a row | Functional | Authenticated; at least one account row | 1. Click an account-number link in `#accountTable`. | Expected: account activity page opens for the selected account. The live DOM links use `activity.htm?id=<accountId>`. |
| PB-OPEN-001 | Open New Account | Open a savings account from an eligible source | Smoke | Authenticated; source account has at least $100 available | 1. Click Open New Account. 2. Select SAVINGS. 3. Select an eligible source account. 4. Click Open New Account. | Observed: the page says a minimum of $100 must be deposited; submitting SAVINGS from an account with funds displayed “Account Opened!” / “Congratulations, your account is now open.” and a linked new account number. |
| PB-OPEN-002 | Open New Account | Open a checking account | Functional | Authenticated; eligible source balance | 1. Open form. 2. Select CHECKING. 3. Choose an eligible funding account. 4. Submit. | Recommended: success confirmation and a new numeric account ID; verify the created account appears in Accounts Overview. |
| PB-OPEN-003 | Open New Account | Boundary: source account below opening minimum | Boundary | Authenticated; source has less than $100 available | 1. Open form. 2. Select either account type. 3. Choose low/zero-available account. 4. Submit. | Recommended: account creation is rejected with a meaningful message and no new account is created. The minimum message is observed; rejection behavior was not exercised. |
| PB-TRANSFER-001 | Transfer Funds | Transfer a valid amount between distinct accounts | Functional | Authenticated; source has sufficient funds; two accounts available | 1. Open Transfer Funds. 2. Enter amount. 3. Select From and To accounts. 4. Click Transfer. | Observed: transferring $1 from one funded account to the newly opened account showed “Transfer Complete!” and confirmed amount/source/destination. |
| PB-TRANSFER-002 | Transfer Funds | Reject invalid or insufficient transfer | Negative | Authenticated | 1. Try blank, non-positive, or greater-than-available amount, or same source/destination. 2. Submit. | Recommended: validation or an explicit failure response; balances must not be changed. Exact message/status is not asserted from this exploratory session. |
| PB-BILL-001 | Bill Pay | Validate required payee/payment fields | Negative | Authenticated; Bill Pay page open | 1. Click Send Payment without filling fields. | Observed: field-level messages: “Payee name is required.”, “Address is required.”, “City is required.”, “State is required.”, “Zip Code is required.”, “Phone number is required.”, “Account number is required.” for account and verification, and “The amount cannot be empty.” No payment was submitted. |
| PB-BILL-002 | Bill Pay | Pay a bill with valid payee and funding account | Functional | Authenticated; valid test payee; funded source | 1. Fill payee name/address/city/state/ZIP/phone. 2. Enter matching Account # and Verify Account #. 3. Enter a positive amount. 4. Select From account. 5. Click Send Payment. | Recommended: payment confirmation identifies payee/amount and account history shows a debit. Not submitted in this walkthrough to avoid another monetary state change. |
| PB-BILL-003 | Bill Pay | Reject mismatched account confirmation | Negative | Authenticated | 1. Fill required payee details. 2. Enter different values in account and verification fields. 3. Enter amount and funding account. 4. Submit. | Recommended: mismatch validation prevents payment; confirm exact current text before asserting. |
| PB-FIND-001 | Find Transactions | Search by amount | Functional | Authenticated; transaction exists | 1. Click Find Transactions. 2. Select account. 3. Enter amount and click its Find Transactions button. | Observed: searching the selected account for amount `1` displayed Transaction Results with Date, Transaction, Debit (-), Credit (+); the matching row showed “Funds Transfer Received” and `$1.00` credit. |
| PB-FIND-002 | Find Transactions | Search by transaction ID | Functional | Authenticated; known transaction ID | 1. Select account. 2. Enter ID in Find by Transaction ID. 3. Click corresponding Find Transactions button. | Expected: matching transaction is returned; invalid/nonexistent IDs should show no results or a user-facing empty state. Confirm live behavior. |
| PB-FIND-003 | Find Transactions | Search by date and date range | Functional | Authenticated; transaction date known | 1. Select account. 2. Search by date, then separately use date-range From/To fields. 3. Use date format `MM-DD-YYYY`. | Observed: page labels the expected date format as `(MM-DD-YYYY)` and offers separate Find Transactions buttons for date and date range. Results should fall within criteria. |
| PB-FIND-004 | Find Transactions | Boundary: invalid date / reversed date range | Boundary | Authenticated | 1. Enter malformed date, then test a start date later than end date. 2. Submit each search. | Recommended: validation or empty results, never a misleading transaction match. Exact error behavior was not exercised. |
| PB-PROFILE-001 | Update Contact Info | Load current contact data | Functional | Authenticated | 1. Click Update Contact Info. 2. Inspect profile fields. | Observed: Update Profile page prepopulates first/last name, street, city, state, ZIP, and phone. No submit was made in this walkthrough. |
| PB-PROFILE-002 | Update Contact Info | Update profile with valid contact data | Functional | Authenticated; use controlled test profile | 1. Change one or more contact fields. 2. Click Update Profile. | Recommended: success confirmation and persisted values after reloading the page. Not exercised because it mutates account profile data. |
| PB-PROFILE-003 | Update Contact Info | Boundary: submit blank contact fields | Boundary | Authenticated; controlled disposable user only | 1. Clear one field at a time or all fields. 2. Submit and inspect validation. | Recommended: preserve required data or show field validation; behavior must be confirmed before asserting. The live form controls did not have HTML `required=true`; no submission was made. |

## Recommended resilient Selenium 4 locators verified against live DOM

The selectors below were checked against the live DOM. Prefer IDs where present; use `name` for Bill Pay's dotted property names; use constrained CSS selectors for unique attributes, table structure, and navigation links. Avoid generated IDs such as the Bill Pay phone field's UUID-like ID. All page navigation selectors below are relative links observed without the session-specific `jsessionid` suffix.

| Screen / element | Recommended Selenium locator | Live DOM evidence / usage |
|---|---|---|
| Home username | `By.name("username")` or `By.cssSelector("input[name='username']")` | `input` name is `username`; no ID. |
| Home password | `By.name("password")` or `By.cssSelector("input[name='password']")` | `input` name is `password`; no ID. |
| Log In button | `By.cssSelector("input[type='submit'][value='Log In']")` | Submit input value is `Log In`. |
| Register navigation | `By.cssSelector("#leftPanel a[href='register.htm']")` | Auth sidebar contains Register link. |
| Authenticated sidebar links | `By.cssSelector("#leftPanel a[href='openaccount.htm']")`, similarly `overview.htm`, `transfer.htm`, `billpay.htm`, `findtrans.htm`, `updateprofile.htm` | The hrefs were observed in `#leftPanel`; anchor text is also visible. |
| Overview title | `By.cssSelector("#rightPanel h1")` | Heading is “Accounts Overview”. |
| Overview table | `By.id("accountTable")` | Table has `id="accountTable"`. |
| Account row numbers | `By.cssSelector("#accountTable tbody tr td:first-child a")` | Each account number is a link to `activity.htm?id=...`. |
| Open-account type | `By.id("type")` | Native select; option values observed: CHECKING `0`, SAVINGS `1`. |
| Open-account funding source | `By.id("fromAccountId")` | Native select with live account IDs as option values. |
| Open-account submit | `By.cssSelector("input[value='Open New Account']")` | Input button displays “Open New Account”. |
| New-account success ID | `By.id("newAccountId")` is not present in the observed live result markup; the successful result rendered a link beneath “Your new account number”. Prefer `By.cssSelector("#rightPanel a[href*='activity.htm?id=']")` and verify it is scoped to the success panel. | Confirm locator against actual successful response DOM before building a Page Object; don't assume an ID from another app version. |
| Transfer amount | `By.id("amount")` | Text input observed with id `amount`. |
| Transfer source | `By.id("fromAccountId")` | Native select populated with account IDs. |
| Transfer destination | `By.id("toAccountId")` | Native select populated with account IDs. |
| Transfer submit | `By.cssSelector("input[type='submit'][value='Transfer']")` | Submit input; success text includes “Transfer Complete!”. |
| Bill Pay payee name | `By.name("payee.name")` | Stable form name; no ID. |
| Bill Pay address fields | `By.name("payee.address.street")`, `.city`, `.state`, `.zipCode` (include full `payee.address.` prefix in each locator argument) | Names observed from form DOM. |
| Bill Pay phone | `By.name("payee.phoneNumber")` | Avoid its observed generated ID. |
| Bill Pay account fields | `By.name("payee.accountNumber")`, `By.name("verifyAccount")` | Matching account/verification input names. |
| Bill Pay amount | `By.name("amount")` | Text input named amount. |
| Bill Pay funding account | `By.name("fromAccountId")` | Native select. |
| Bill Pay submit | `By.cssSelector("input[value='Send Payment']")` | Button value is Send Payment. |
| Bill Pay validation | `By.cssSelector("#rightPanel .error")` | Live empty-submit messages used class `error`. Scope by field row where possible to avoid ambiguous matches. |
| Find account | `By.id("accountId")` | Native select, includes all accounts. |
| Find by transaction ID | `By.id("transactionId")` and `By.id("findById")` | Input and dedicated submit button. |
| Find by date | `By.id("transactionDate")` and `By.id("findByDate")` | Input and dedicated button; format shown as MM-DD-YYYY. |
| Find by date range | `By.id("fromDate")`, `By.id("toDate")`, `By.id("findByDateRange")` | Pair of date text inputs and dedicated button. |
| Find by amount | `By.id("amount")` and `By.id("findByAmount")` | Input and dedicated button. |
| Transaction results | `By.cssSelector("#rightPanel table")` plus row/cell locators | Result table headings were Date, Transaction, Debit (-), Credit (+). |
| Profile fields | `By.id("customer.firstName")`, `By.id("customer.lastName")`, `By.id("customer.address.street")`, `By.id("customer.address.city")`, `By.id("customer.address.state")`, `By.id("customer.address.zipCode")`, `By.id("customer.phoneNumber")` | IDs are dotted strings. Selenium's `By.id` accepts them literally; CSS ID selectors would require escaping dots. |
| Update profile submit | `By.cssSelector("input[value='Update Profile']")` | Submit control value is Update Profile. |

### Locator and test-design guidance

- For CSS selectors, use `#id` only when the ID is stable and has no special-character escaping issue. For dotted IDs, Selenium `By.id("customer.address.city")` is simpler and directly matches the literal ID.
- Use `By.name` for Bill Pay fields with stable form names, particularly where the DOM assigns a generated ID.
- Avoid positional account selection as a business rule. Read account IDs from the live overview table or select by the actual `<option value>`.
- Use `WebDriverWait` for page headings, async select population, result rows, and success/error messages. Don't use fixed sleeps.
- Assert user-visible outcomes: headings, confirmation text, account row presence, validation messages, and transaction result content. Avoid asserting demo account balances as fixed constants.
- Isolate any test that creates accounts, transfers money, pays bills, or edits profile data. Those operations mutate the shared public demo state.

## Suggested execution order

1. Login smoke and Accounts Overview.
2. Read-only transaction searches.
3. Negative login and Bill Pay required-field validation.
4. Account creation and transfer workflows in a dedicated resettable environment.
5. Profile update and bill payment only with controlled disposable data, followed by cleanup/reset supported by the environment (never via Admin database controls in this suite).
