# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build and Test Commands

```bash
# Full build with all checks (default goal)
mvn

# Run all tests only
mvn test

# Run a single test class
mvn test -Dtest=CSVParserTest

# Run a specific test method
mvn test -Dtest=CSVParserTest#testGetHeaderMap

# Code coverage report (ignores coverage thresholds)
mvn clean site -Dcommons.jacoco.haltOnFailure=false -Pjacoco

# JMH benchmarks (requires benchmark prereq setup — see BENCHMARK.md)
mvn test -Pbenchmark
mvn test -Pbenchmark -Dbenchmark=read

# Simple performance test (no JMH)
mvn test -Dtest=PerformanceTest

# Run individual static analysis tools interactively
mvn checkstyle:check
mvn spotbugs:check
mvn pmd:check
mvn apache-rat:check
```

The default `mvn` goal runs: `clean verify apache-rat:check japicmp:cmp spotbugs:check pmd:check pmd:cpd-check javadoc:javadoc checkstyle:check`. Before submitting a PR, always run bare `mvn` to ensure all checks pass.

## Architecture

All public API lives in `src/main/java/org/apache/commons/csv/`. The library has no subpackages — everything is in the root package `org.apache.commons.csv`.

### Public API classes

- **`CSVFormat`** — immutable configuration object. The entry point for almost everything. Predefined constants (`DEFAULT`, `EXCEL`, `MYSQL`, `RFC4180`, `TDF`, `ORACLE`, `POSTGRESQL_CSV`, `POSTGRESQL_TEXT`, `MONGODB_CSV`, `MONGODB_TSV`, `INFORMIX_UNLOAD`, `INFORMIX_UNLOAD_CSV`) cover common dialects. Custom formats are built via the fluent builder: `CSVFormat.EXCEL.builder().setNullString("N/A").get()`. `CSVFormat` also has convenience `parse()` and `print()` factory methods that delegate to `CSVParser`/`CSVPrinter`.

- **`CSVParser`** — forward-only streaming reader. Implements `Iterable<CSVRecord>` and `Closeable`. Instantiated via static factories (`CSVParser.parse(file, charset, format)`) or via `CSVFormat#parse(Reader)`. Supports `stream()` for Java Streams API usage.

- **`CSVPrinter`** — writes CSV to any `Appendable`. Key methods: `print(Object)`, `println()`, `printRecord(Object...)`, `printRecords(ResultSet)`. Thread-safe via `ReentrantLock`.

- **`CSVRecord`** — a single parsed row. Values accessible by column index, header name (String), or enum constant. Implements `Iterable<String>` and `Serializable`.

- **`DuplicateHeaderMode`** — enum controlling behaviour when duplicate column headers appear (`ALLOW_ALL`, `ALLOW_EMPTY`, `DISALLOW`).

- **`QuoteMode`** — enum controlling when values are quoted during printing.

- **`CSVException`** — checked exception for parsing errors.

### Internal (package-private) classes

- **`Lexer`** — character-level tokenizer. Reads from `ExtendedBufferedReader`, emits `Token` objects consumed by `CSVParser`. Configured entirely from `CSVFormat` at construction time.

- **`ExtendedBufferedReader`** — wraps `Reader` with line-number tracking and single-character lookahead (`peek()`).

- **`Token`** — mutable value object reused per record to avoid allocation. `Token.Type` distinguishes `TOKEN` (field), `EORECORD` (end of row), `EOF`, and `INVALID`.

- **`Constants`** — `char`/`int` constants for CR, LF, SP, etc.

### Data flow

`Reader` → `ExtendedBufferedReader` → `Lexer` (produces `Token`s) → `CSVParser` (assembles `CSVRecord`s) → caller

## Code Style

- Spaces only, no tabs.
- Checkstyle config: `src/conf/checkstyle/checkstyle.xml` (suppressions in `checkstyle-suppressions.xml`).
- SpotBugs exclusions: `src/site/resources/spotbugs/spotbugs-exclude-filter.xml`.
- All source files must carry the Apache 2.0 license header (enforced by `apache-rat:check`).
- API compatibility is enforced against the previous release by `japicmp`; adding public methods/fields to existing classes is fine, removing or changing signatures is not.
- JaCoCo enforces minimum coverage thresholds (instruction ≥ 99%, branch ≥ 97%) — keep test coverage high.
- Create minimal diffs: disable "reformat on save" and "organize imports on save" in your IDE.
