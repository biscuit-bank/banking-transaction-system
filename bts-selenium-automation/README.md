# BTS Banking Portal — Selenium 4 UI Automation Suite (POM)

End-to-end automated UI test suite built with **Java 17+**, **Selenium 4**, **TestNG**, and the **Page Object Model (POM)** design pattern for the **Banking Transaction System (BTS — Biscuit Bank Team)**.

## Coverage Summary (29 Automated E2E Tests)

| Suite Class | Tests | Traceability |
| :--- | :---: | :--- |
| `AuthUiTest` | 6 | `US-01`, `US-02`, `AUTH-01`, `AUTH-05`, `AUTH-06`, `TC-REG-02`, `TC-AUTH-01..02` |
| `CustomerFlowsUiTest` | 10 | `US-03`, `US-05..16`, `US-19`, `BR-01..27`, `TC-CUS-01`, `TC-ACC-01..05`, `TC-TX-01..05`, `TC-STMT-01..02` |
| `AdminFlowsUiTest` | 9 | `US-03`, `US-21..24`, `ADM-01..06`, `BR-20`, `BR-25`, `SEC-11`, `TC-ADM-02..05`, `TC-ACC-07` |
| `SecurityAndResponsiveUiTest` | 4 | `US-04`, `US-25`, `NFR-06`, `NFR-12`, `TC-UI-01`, `TC-UI-03` |

## How to Run (VS Code / PowerShell)

```powershell
# Run all 29 E2E tests (auto-detects Spring Boot on localhost:8080, or starts built-in local server)
mvn clean test

# Run explicitly against live Spring Boot (http://localhost:8080)
mvn clean test "-DbaseUrl=http://localhost:8080"

# Run in Headless Chrome mode
mvn clean test "-Dheadless=true"
```

- **TestNG HTML Report:** `target/surefire-reports/index.html`
- **Failure Screenshots:** `target/screenshots/`
