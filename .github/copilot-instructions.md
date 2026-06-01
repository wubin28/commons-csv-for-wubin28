# Apache Commons CSV — Copilot Instructions

## Build & Test Commands

```bash
# Full build (tests + all checks: RAT, SpotBugs, PMD, Checkstyle, japicmp, Javadoc)
mvn

# Tests only (skip license check — required when adding new files without Apache headers)
mvn test -Drat.skip=true

# Run a single test class
mvn test -Drat.skip=true -Dtest=CSVParserTest

# Run a single test method
mvn test -Drat.skip=true -Dtest=CSVParserTest#testGetHeaderNames

# Coverage report (ignore coverage failures)
mvn clean site -Dcommons.jacoco.haltOnFailure=false -Pjacoco
```

The default Maven goal runs: `clean verify apache-rat:check japicmp:cmp spotbugs:check pmd:check pmd:cpd-check javadoc:javadoc checkstyle:check`

## Architecture

The library parses and writes CSV files. The data flow for **parsing** is:

```
Reader / File / URL / String
  → ExtendedBufferedReader   (buffered reader with look-ahead and line tracking)
    → Lexer                  (tokenizer: produces Token objects — TOKEN, EORECORD, EOF, COMMENT)
      → CSVParser            (assembles tokens into CSVRecord objects; Iterable/Stream API)
        → CSVRecord          (immutable; values accessed by index or by header name)
```

For **writing**, `CSVPrinter` wraps any `Appendable` and formats values according to `CSVFormat`.

**`CSVFormat`** is the central configuration object (immutable, builder pattern). It controls delimiter, quote char, escape char, record separator, header handling, null string, comment marker, and more. Predefined formats exist for common dialects: `DEFAULT`, `EXCEL`, `RFC4180`, `MYSQL`, `POSTGRESQL_CSV`, `TDF`, `MONGODB_CSV`, etc. Always extend a predefined format via its builder rather than constructing from scratch.

**`Token`** is a package-private contract between `Lexer` and `CSVParser`. Its `type` field drives the parser state machine.

## Key Conventions

### Apache License Header
Every new `.java` file must begin with the standard Apache License 2.0 header (see `src/conf/checkstyle/checkstyle-header.txt`). Without it, `apache-rat:check` fails. Use `-Drat.skip=true` during development.

### Checkstyle Rules
Enforced by `src/conf/checkstyle/checkstyle.xml`. Notable rules:
- **No tabs** — spaces only
- **No star imports** (`AvoidStarImport`)
- **All local variables and parameters must be `final`** (`FinalLocalVariable`, `FinalParameters`)
- **Import order**: `java.*`, then `javax.*`, then `org.*`, each group separated by a blank line
- **Max line length**: 160 characters
- **No trailing spaces**
- **No `@author` tags** (deprecated by the project)
- **`@Override` required** when applicable

### CSVFormat Builder Pattern
`CSVFormat` is immutable; all customization goes through `CSVFormat.Builder`:
```java
CSVFormat format = CSVFormat.EXCEL.builder()
    .setHeader("Col1", "Col2")
    .setNullString("N/A")
    .get();
```
Do **not** use the deprecated `CSVFormat.with*()` methods — they are superseded by the builder (since 1.9.0).

### Test Resource Files
Test CSV/text fixture files live under `src/test/resources/org/apache/commons/csv/`. Each JIRA issue that adds a fixture file has its own subdirectory (e.g., `CSV-141/`, `CSV-198/`). These files are excluded from RAT checks in `pom.xml`.

### Commit Message Format
Commit messages must reference the JIRA ticket: `[CSV-123] Brief description`. Use `[doc]` or `[javadoc]` for trivial documentation-only changes.

### JaCoCo Coverage Thresholds
The build enforces high coverage minimums (defined in `pom.xml`): 100% class ratio, 99% instruction/method/line ratios, 97% branch/complexity ratios. New code paths must be tested.

### API Compatibility
`japicmp` checks binary and source compatibility against the previous release (`commons.bc.version` in `pom.xml`). Avoid breaking public API changes.
