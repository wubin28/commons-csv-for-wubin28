# Spec for `Strict Header Schema Validation Mode` v1 in `commons-csv`

## 1. Purpose

This spec defines first version of `Strict Header Schema Validation Mode` for Apache `commons-csv`, scoped to 3 rules implemented in this order:

1. `requiredHeaders`
2. `allowUnknownHeaders`
3. `enforceHeaderOrder`

Goal: let parser fail fast during header initialization when CSV header schema violates business contract, while preserving existing default behavior for callers that do not opt in.

This spec is written to drive TDD. It focuses on:

- business intent
- precise functional behavior
- happy path and sad path test cases in given / when / then form
- most likely code changes in production and test code

## 2. Source Understanding Summary

Based on current code and related materials:

- best runtime hook is `CSVParser.createHeaders()`
- best config hook is `CSVFormat.Builder`
- `CSVRecord` should stay unchanged for this feature; parser should fail before records are exposed
- current header behavior already validates:
  - missing header names
  - duplicate header names
  - case-insensitive lookup when `ignoreHeaderCase=true`

Most relevant existing code:

- [`src/main/java/org/apache/commons/csv/CSVFormat.java`](/Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVFormat.java)
- [`src/main/java/org/apache/commons/csv/CSVParser.java`](/Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVParser.java)
- [`src/main/java/org/apache/commons/csv/CSVRecord.java`](/Users/binwu/OOR/katas/commons-csv/src/main/java/org/apache/commons/csv/CSVRecord.java)
- [`src/test/java/org/apache/commons/csv/CSVFormatTest.java`](/Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVFormatTest.java)
- [`src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java`](/Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVDuplicateHeaderTest.java)
- [`src/test/java/org/apache/commons/csv/CSVParserTest.java`](/Users/binwu/OOR/katas/commons-csv/src/test/java/org/apache/commons/csv/CSVParserTest.java)
- [`dialogs/01-1-understanding-the-source-code.md`](/Users/binwu/OOR/katas/commons-csv/dialogs/01-1-understanding-the-source-code.md)

## 3. Agreed Design Decisions

### 3.1 Header sources to validate

Both sources must be validated:

- actual first-row header when `setHeader()` uses empty varargs
- explicit effective header when caller uses `setHeader("...")`

Reason: both paths converge to `headerRecord` inside `CSVParser.createHeaders()`.

### 3.2 Case sensitivity

All 3 new rules must reuse existing `ignoreHeaderCase` semantics:

- `ignoreHeaderCase=false`: header name comparison is case-sensitive
- `ignoreHeaderCase=true`: header name comparison is case-insensitive

For `enforceHeaderOrder=true`, only name comparison becomes case-insensitive. Column position still must match exactly.

### 3.3 Rule naming

Use `allowUnknownHeaders`.

`allowUnknowHeaders` is treated as typo from training material and must not be used in code or final spec.

### 3.4 Failure timing

Runtime schema violations must fail during parser initialization, before any `CSVRecord` is returned.

Exception type for v1:

- `IllegalArgumentException`

Reason:

- existing header validation already throws `IllegalArgumentException`
- keeps first version aligned with current style

### 3.5 Backward compatibility

Default behavior must remain compatible:

- no new validation unless caller opts in
- existing parsing, header map behavior, duplicate-header behavior, and `CSVRecord` behavior must remain unchanged by default

## 4. Proposed API

Add new builder methods:

```java
CSVFormat.Builder setRequiredHeaders(String... requiredHeaders)
CSVFormat.Builder setAllowUnknownHeaders(boolean allowUnknownHeaders)
CSVFormat.Builder setEnforceHeaderOrder(boolean enforceHeaderOrder)
```

Add new getters on `CSVFormat`:

```java
String[] getRequiredHeaders()
boolean getAllowUnknownHeaders()
boolean getEnforceHeaderOrder()
```

Recommended defaults:

- `requiredHeaders = null` or empty
- `allowUnknownHeaders = true`
- `enforceHeaderOrder = false`

Recommended semantic boundaries:

- `requiredHeaders` means minimum required set only
- `allowUnknownHeaders=false` requires explicit schema baseline from `setHeader("...")`
- `enforceHeaderOrder=true` requires explicit schema baseline from `setHeader("...")`

## 5. Shared Definitions

- `effective header`: final header array used by parser after current `setHeader(...)` rules are resolved
- `schema baseline`: explicit header declared by caller through `setHeader("...")`
- `actual header`: first row read from CSV when `setHeader()` uses empty varargs
- `required header`: header that must exist in effective header
- `unknown header`: header appearing in effective header but not allowed by schema baseline

## 6. Shared Non-Goals

This v1 spec does not include:

- header alias or canonical header mapping
- column type validation
- record-level business rule validation
- printer-side schema output
- multiple schema profiles

## 7. Rule 1: `requiredHeaders`

### 7.1 Why

Without `requiredHeaders`, caller can parse structurally valid CSV that is semantically unusable for business flow.

Typical pain:

- security broker imports account transaction CSV
- file parses successfully
- `accountId` or `tradeDate` column is missing
- failure appears later in business mapping, reconciliation, or persistence layer
- root cause becomes harder to trace because parser accepted bad template

Business example:

- expected columns: `accountId,tradeDate,amount,currency`
- supplier sends: `accountId,amount,currency`
- parser should fail immediately because `tradeDate` is mandatory for settlement and audit logic

### 7.2 What

#### Functional description

When caller configures `requiredHeaders`, parser shall reject any effective header that does not contain all configured required header names.

#### EARS requirements

- Ubiquitous:
  - The `CSVFormat.Builder` shall allow caller to configure zero or more required header names.
- Event-driven:
  - When parser initializes header metadata, the parser shall compare configured `requiredHeaders` against effective header names.
- Event-driven:
  - When `ignoreHeaderCase=true`, the parser shall compare required header names case-insensitively.
- Unwanted behaviour:
  - If one or more required header names are absent from effective header, then the parser shall throw `IllegalArgumentException` during parser initialization.
- Ubiquitous:
  - The parser shall not reject extra headers because of `requiredHeaders` alone.
- Ubiquitous:
  - The parser shall preserve existing behavior when `requiredHeaders` is not configured or is empty.

#### Happy path

Input:

- schema baseline absent or present
- effective header contains every required header

Output:

- parser initializes successfully
- existing header map and header name behavior remain unchanged

#### Boundary conditions

- empty `requiredHeaders`: feature disabled
- duplicate names inside `requiredHeaders`: should be rejected as invalid static config in `CSVFormat.validate()`
- null or blank names inside `requiredHeaders`: should be rejected as invalid static config in `CSVFormat.validate()`
- case-insensitive match allowed only when `ignoreHeaderCase=true`
- rule applies to both:
  - auto-detected header
  - explicit header

#### Sad path

- missing one required header
- missing several required headers
- same logical name differs only by case while `ignoreHeaderCase=false`
- invalid static config contains null / blank / duplicate required names

### 7.3 Given / When / Then tests

#### Happy path tests

1. `givenAutoDetectedHeaderContainsAllRequiredHeaders_whenParsing_thenParserInitializesSuccessfully`
   - Given CSV first row `accountId,tradeDate,amount`
   - And format uses `setHeader()`
   - And format uses `setRequiredHeaders("accountId", "tradeDate")`
   - When parser is created
   - Then parser does not throw
   - And `getHeaderNames()` returns `["accountId", "tradeDate", "amount"]`

2. `givenExplicitHeaderContainsAllRequiredHeaders_whenParsing_thenParserInitializesSuccessfully`
   - Given format uses `setHeader("accountId", "tradeDate", "amount")`
   - And format uses `setRequiredHeaders("accountId", "amount")`
   - When parser is created
   - Then parser does not throw

3. `givenIgnoreHeaderCaseEnabledAndRequiredHeadersDifferOnlyByCase_whenParsing_thenParserInitializesSuccessfully`
   - Given CSV first row `AccountId,TradeDate,Amount`
   - And format uses `setHeader()`
   - And format uses `setIgnoreHeaderCase(true)`
   - And format uses `setRequiredHeaders("accountid", "tradedate")`
   - When parser is created
   - Then parser does not throw

#### Sad path tests

4. `givenAutoDetectedHeaderMissesRequiredHeader_whenParsing_thenParserFailsFastWithMeaningfulMessage`
   - Given CSV first row `accountId,amount`
   - And format uses `setHeader()`
   - And format uses `setRequiredHeaders("accountId", "tradeDate")`
   - When parser is created
   - Then `IllegalArgumentException` is thrown
   - And message mentions missing required header `tradeDate`

5. `givenExplicitHeaderMissesSeveralRequiredHeaders_whenParsing_thenParserFailsFastWithAllMissingNames`
   - Given format uses `setHeader("accountId", "amount")`
   - And format uses `setRequiredHeaders("accountId", "tradeDate", "currency")`
   - When parser is created
   - Then `IllegalArgumentException` is thrown
   - And message mentions `tradeDate` and `currency`

6. `givenIgnoreHeaderCaseDisabledAndRequiredHeaderDiffersByCase_whenParsing_thenParserFails`
   - Given CSV first row `AccountId,TradeDate`
   - And format uses `setHeader()`
   - And format uses `setIgnoreHeaderCase(false)`
   - And format uses `setRequiredHeaders("accountId")`
   - When parser is created
   - Then `IllegalArgumentException` is thrown

7. `givenRequiredHeadersContainBlankName_whenBuildingFormat_thenFormatValidationFails`
   - Given builder uses `setRequiredHeaders("accountId", "")`
   - When `get()` is called
   - Then `IllegalArgumentException` is thrown

8. `givenRequiredHeadersContainDuplicateLogicalNames_whenBuildingFormat_thenFormatValidationFails`
   - Given builder uses `setRequiredHeaders("accountId", "accountId")`
   - When `get()` is called
   - Then `IllegalArgumentException` is thrown

### 7.4 Most likely code changes

#### Production code change 1: `CSVFormat.Builder` fields and setters

Before:

```java
private String[] headers;

private boolean ignoreEmptyLines;

private boolean ignoreHeaderCase;

private boolean ignoreSurroundingSpaces;
```

After:

```java
private String[] headers;

private String[] requiredHeaders;

private boolean allowUnknownHeaders = true;

private boolean enforceHeaderOrder;

private boolean ignoreEmptyLines;

private boolean ignoreHeaderCase;

private boolean ignoreSurroundingSpaces;
```

Before:

```java
public Builder setHeader(final String... header) {
    this.headers = CSVFormat.clone(header);
    return this;
}
```

After:

```java
public Builder setHeader(final String... header) {
    this.headers = CSVFormat.clone(header);
    return this;
}

public Builder setRequiredHeaders(final String... requiredHeaders) {
    this.requiredHeaders = CSVFormat.clone(requiredHeaders);
    return this;
}
```

#### Production code change 2: `CSVFormat` immutable state and getters

Before:

```java
/** Array of header column names. */
private final String[] headers;

/** Array of header comment lines. */
private final String[] headerComments;
```

After:

```java
/** Array of header column names. */
private final String[] headers;

/** Array of required header names. */
private final String[] requiredHeaders;

/** Array of header comment lines. */
private final String[] headerComments;

/** Whether headers outside schema baseline are allowed. */
private final boolean allowUnknownHeaders;

/** Whether effective header order must match schema baseline order. */
private final boolean enforceHeaderOrder;
```

Before:

```java
public String[] getHeader() {
    return headers != null ? headers.clone() : null;
}
```

After:

```java
public String[] getHeader() {
    return headers != null ? headers.clone() : null;
}

public String[] getRequiredHeaders() {
    return requiredHeaders != null ? requiredHeaders.clone() : null;
}
```

#### Production code change 3: `CSVFormat.validate()` static validation

Before:

```java
// Validate headers
if (headers != null && duplicateHeaderMode != DuplicateHeaderMode.ALLOW_ALL) {
    final Set<String> dupCheckSet = new HashSet<>(headers.length);
    final boolean emptyDuplicatesAllowed = duplicateHeaderMode == DuplicateHeaderMode.ALLOW_EMPTY;
    for (final String header : headers) {
        final boolean blank = isBlank(header);
        final boolean containsHeader = !dupCheckSet.add(blank ? "" : header);
        if (containsHeader && !(blank && emptyDuplicatesAllowed)) {
            throw new IllegalArgumentException(String.format(
                    "The header contains a duplicate name: \"%s\" in %s. If this is valid then use CSVFormat.Builder.setDuplicateHeaderMode().", header,
                    Arrays.toString(headers)));
        }
    }
}
```

After:

```java
// Validate headers
if (headers != null && duplicateHeaderMode != DuplicateHeaderMode.ALLOW_ALL) {
    final Set<String> dupCheckSet = new HashSet<>(headers.length);
    final boolean emptyDuplicatesAllowed = duplicateHeaderMode == DuplicateHeaderMode.ALLOW_EMPTY;
    for (final String header : headers) {
        final boolean blank = isBlank(header);
        final boolean containsHeader = !dupCheckSet.add(blank ? "" : header);
        if (containsHeader && !(blank && emptyDuplicatesAllowed)) {
            throw new IllegalArgumentException(String.format(
                    "The header contains a duplicate name: \"%s\" in %s. If this is valid then use CSVFormat.Builder.setDuplicateHeaderMode().", header,
                    Arrays.toString(headers)));
        }
    }
}
if (requiredHeaders != null && requiredHeaders.length > 0) {
    final Set<String> requiredCheckSet = new HashSet<>(requiredHeaders.length);
    for (final String requiredHeader : requiredHeaders) {
        if (isBlank(requiredHeader)) {
            throw new IllegalArgumentException("requiredHeaders must not contain null, empty, or blank names");
        }
        if (!requiredCheckSet.add(requiredHeader)) {
            throw new IllegalArgumentException("requiredHeaders must not contain duplicate names");
        }
    }
}
```

#### Production code change 4: `CSVParser.createHeaders()` runtime validation hook

Before:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing missing/duplicate validation
    }
}
```

After:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing missing/duplicate validation
    }
    validateRequiredHeaders(headerRecord);
}
```

Suggested helper:

```java
private void validateRequiredHeaders(final String[] headerRecord) {
    final String[] requiredHeaders = format.getRequiredHeaders();
    if (requiredHeaders == null || requiredHeaders.length == 0) {
        return;
    }
    final Set<String> actualHeaders = normalizeHeaders(headerRecord);
    final List<String> missing = new ArrayList<>();
    for (final String requiredHeader : requiredHeaders) {
        if (!actualHeaders.contains(normalizeHeader(requiredHeader))) {
            missing.add(requiredHeader);
        }
    }
    if (!missing.isEmpty()) {
        throw new IllegalArgumentException("Missing required headers " + missing + " in " + Arrays.toString(headerRecord));
    }
}
```

#### Test code change 1: `CSVFormatTest`

Before:

```java
@Test
void testGetHeader() {
    final String[] header = { "one", "two", "three" };
    final CSVFormat formatWithHeader = CSVFormat.DEFAULT.withHeader(header);
    final String[] headerCopy = formatWithHeader.getHeader();
    headerCopy[0] = "A";
    headerCopy[1] = "B";
    headerCopy[2] = "C";
    assertFalse(Arrays.equals(formatWithHeader.getHeader(), headerCopy));
    assertNotSame(formatWithHeader.getHeader(), headerCopy);
}
```

After:

```java
@Test
void testGetHeader() {
    final String[] header = { "one", "two", "three" };
    final CSVFormat formatWithHeader = CSVFormat.DEFAULT.withHeader(header);
    final String[] headerCopy = formatWithHeader.getHeader();
    headerCopy[0] = "A";
    headerCopy[1] = "B";
    headerCopy[2] = "C";
    assertFalse(Arrays.equals(formatWithHeader.getHeader(), headerCopy));
    assertNotSame(formatWithHeader.getHeader(), headerCopy);
}

@Test
void testGetRequiredHeaders() {
    final CSVFormat format = CSVFormat.DEFAULT.builder()
            .setRequiredHeaders("accountId", "tradeDate")
            .get();
    final String[] copy = format.getRequiredHeaders();
    copy[0] = "mutated";
    assertArrayEquals(new String[] {"accountId", "tradeDate"}, format.getRequiredHeaders());
}
```

#### Test code change 2: new parser-focused tests

Before:

```java
@ParameterizedTest
@MethodSource(value = {"duplicateHeaderData"})
void testCSVParser(final DuplicateHeaderMode duplicateHeaderMode,
                          final boolean allowMissingColumnNames,
                          final boolean ignoreHeaderCase,
                          final String[] headers,
        final boolean valid) throws IOException {
    final CSVFormat format = CSVFormat.DEFAULT.builder()
            .setDuplicateHeaderMode(duplicateHeaderMode)
            .setAllowMissingColumnNames(allowMissingColumnNames)
            .setIgnoreHeaderCase(ignoreHeaderCase)
            .setNullString("NULL")
            .setHeader()
            .get();
    final String input = Arrays.stream(headers)
            .map(s -> s == null ? format.getNullString() : s)
            .collect(Collectors.joining(format.getDelimiterString()));
    if (valid) {
        try (CSVParser parser = CSVParser.parse(input, format)) {
            final List<String> expected = Arrays.stream(headers).filter(s -> s != null).collect(Collectors.toList());
            Assertions.assertEquals(expected, parser.getHeaderNames(), "HeaderNames");
        }
    } else {
        Assertions.assertThrows(IllegalArgumentException.class, () -> CSVParser.parse(input, format));
    }
}
```

After:

```java
@Test
void givenAutoDetectedHeaderMissesRequiredHeader_whenParsing_thenParserFailsFastWithMeaningfulMessage() {
    final CSVFormat format = CSVFormat.DEFAULT.builder()
            .setHeader()
            .setRequiredHeaders("accountId", "tradeDate")
            .get();

    final IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> CSVParser.parse("accountId,amount\n1,100\n", format));

    assertTrue(ex.getMessage().contains("tradeDate"));
}
```

### 7.5 TDD implementation slice

Implement first:

1. format builder field + getter + validation
2. one failing parser test for missing required header
3. minimal runtime validation in `createHeaders()`
4. matrix tests for case sensitivity and explicit header source

## 8. Rule 2: `allowUnknownHeaders`

### 8.1 Why

Without `allowUnknownHeaders=false`, parser accepts CSV files that contain unexpected columns. That hides template drift, typoed column names, and upstream contract breaks.

Typical pain:

- upstream system silently adds `ammount` instead of `amount`
- parser accepts file
- business code still reads `amount`, gets wrong or missing values
- defect is discovered later and is harder to attribute to input schema

Business example:

- expected schema baseline: `accountId,tradeDate,amount`
- actual header: `accountId,tradeDate,ammount`
- parser should reject file because `ammount` is not part of approved template

### 8.2 What

#### Functional description

When caller disables `allowUnknownHeaders`, parser shall reject any effective header that contains header names not declared by explicit schema baseline.

#### EARS requirements

- Ubiquitous:
  - The `CSVFormat.Builder` shall allow caller to configure whether unknown headers are allowed.
- Event-driven:
  - When parser initializes header metadata and `allowUnknownHeaders=false`, the parser shall compare effective header names against schema baseline header names.
- Event-driven:
  - When `ignoreHeaderCase=true`, the parser shall compare unknown header names case-insensitively.
- Unwanted behaviour:
  - If `allowUnknownHeaders=false` and effective header contains one or more header names outside schema baseline, then the parser shall throw `IllegalArgumentException` during parser initialization.
- Unwanted behaviour:
  - If `allowUnknownHeaders=false` and no explicit schema baseline exists, then `CSVFormat.validate()` shall throw `IllegalArgumentException`.
- Ubiquitous:
  - The parser shall preserve existing behavior when `allowUnknownHeaders=true`.

#### Happy path

Input:

- explicit schema baseline exists
- effective header contains only names from schema baseline

Output:

- parser initializes successfully

#### Boundary conditions

- this rule needs explicit `setHeader("...")` as full allowed schema baseline
- auto-detected header source can still be validated against explicit schema baseline when caller also skips header row via `setSkipHeaderRecord(true)`
- if effective header is explicit header itself, rule still applies but is trivially satisfied unless config is inconsistent elsewhere
- `requiredHeaders` and `allowUnknownHeaders` are independent:
  - required set may be subset of allowed set

#### Sad path

- unknown header appears in actual CSV first row
- unknown header differs only by case while `ignoreHeaderCase=false`
- caller disables unknown headers without explicit schema baseline

### 8.3 Given / When / Then tests

#### Happy path tests

1. `givenActualHeaderMatchesExplicitSchema_whenUnknownHeadersDisallowed_thenParserInitializesSuccessfully`
   - Given CSV first row `accountId,tradeDate,amount`
   - And format uses `setHeader("accountId", "tradeDate", "amount")`
   - And format uses `setSkipHeaderRecord(true)`
   - And format uses `setAllowUnknownHeaders(false)`
   - When parser is created
   - Then parser does not throw

2. `givenIgnoreHeaderCaseEnabledAndActualHeaderMatchesSchemaByCaseInsensitiveComparison_whenUnknownHeadersDisallowed_thenParserInitializesSuccessfully`
   - Given CSV first row `AccountId,TradeDate,Amount`
   - And format uses explicit schema baseline in lowercase
   - And format uses `setIgnoreHeaderCase(true)`
   - And format uses `setAllowUnknownHeaders(false)`
   - When parser is created
   - Then parser does not throw

#### Sad path tests

3. `givenActualHeaderContainsUnknownColumn_whenUnknownHeadersDisallowed_thenParserFailsFast`
   - Given CSV first row `accountId,tradeDate,ammount`
   - And format uses explicit schema baseline `accountId,tradeDate,amount`
   - And format uses `setSkipHeaderRecord(true)`
   - And format uses `setAllowUnknownHeaders(false)`
   - When parser is created
   - Then `IllegalArgumentException` is thrown
   - And message mentions unknown header `ammount`

4. `givenActualHeaderContainsCaseDifferentUnknownColumnAndIgnoreHeaderCaseDisabled_whenUnknownHeadersDisallowed_thenParserFails`
   - Given CSV first row `ACCOUNTID,tradeDate,amount`
   - And format uses explicit schema baseline `accountId,tradeDate,amount`
   - And format uses `setIgnoreHeaderCase(false)`
   - And format uses `setAllowUnknownHeaders(false)`
   - When parser is created
   - Then `IllegalArgumentException` is thrown

5. `givenUnknownHeadersDisallowedWithoutExplicitSchemaBaseline_whenBuildingFormat_thenFormatValidationFails`
   - Given builder uses `setHeader()`
   - And builder uses `setAllowUnknownHeaders(false)`
   - When `get()` is called
   - Then `IllegalArgumentException` is thrown

### 8.4 Most likely code changes

#### Production code change 1: `CSVFormat.Builder` setter

Before:

```java
public Builder setIgnoreHeaderCase(final boolean ignoreHeaderCase) {
    this.ignoreHeaderCase = ignoreHeaderCase;
    return this;
}
```

After:

```java
public Builder setIgnoreHeaderCase(final boolean ignoreHeaderCase) {
    this.ignoreHeaderCase = ignoreHeaderCase;
    return this;
}

public Builder setAllowUnknownHeaders(final boolean allowUnknownHeaders) {
    this.allowUnknownHeaders = allowUnknownHeaders;
    return this;
}
```

#### Production code change 2: `CSVFormat` getter and validation

Before:

```java
public boolean getIgnoreHeaderCase() {
    return ignoreHeaderCase;
}
```

After:

```java
public boolean getIgnoreHeaderCase() {
    return ignoreHeaderCase;
}

public boolean getAllowUnknownHeaders() {
    return allowUnknownHeaders;
}
```

Before:

```java
private void validate() throws IllegalArgumentException {
    // existing static validation
}
```

After:

```java
private void validate() throws IllegalArgumentException {
    // existing static validation
    if (!allowUnknownHeaders && (headers == null || headers.length == 0)) {
        throw new IllegalArgumentException(
                "allowUnknownHeaders=false requires explicit schema baseline via CSVFormat.Builder.setHeader(\"...\")");
    }
}
```

#### Production code change 3: `CSVParser.createHeaders()` unknown-header validation

Before:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing validation
    }
    validateRequiredHeaders(headerRecord);
}
```

After:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing validation
    }
    validateRequiredHeaders(headerRecord);
    validateUnknownHeaders(headerRecord, formatHeader);
}
```

Suggested helper:

```java
private void validateUnknownHeaders(final String[] headerRecord, final String[] formatHeader) {
    if (format.getAllowUnknownHeaders()) {
        return;
    }
    final Set<String> allowedHeaders = normalizeHeaders(formatHeader);
    final List<String> unknown = new ArrayList<>();
    for (final String header : headerRecord) {
        if (!allowedHeaders.contains(normalizeHeader(header))) {
            unknown.add(header);
        }
    }
    if (!unknown.isEmpty()) {
        throw new IllegalArgumentException("Unknown headers " + unknown + " in " + Arrays.toString(headerRecord));
    }
}
```

#### Test code change 1: `CSVFormatTest`

Before:

```java
@Test
void testGetDuplicateHeaderMode() {
    final CSVFormat.Builder builder = CSVFormat.DEFAULT.builder();
    assertEquals(DuplicateHeaderMode.ALLOW_ALL, builder.get().getDuplicateHeaderMode());
    assertEquals(DuplicateHeaderMode.ALLOW_ALL, builder.setDuplicateHeaderMode(DuplicateHeaderMode.ALLOW_ALL).get().getDuplicateHeaderMode());
    assertEquals(DuplicateHeaderMode.ALLOW_EMPTY, builder.setDuplicateHeaderMode(DuplicateHeaderMode.ALLOW_EMPTY).get().getDuplicateHeaderMode());
    assertEquals(DuplicateHeaderMode.DISALLOW, builder.setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW).get().getDuplicateHeaderMode());
}
```

After:

```java
@Test
void testGetAllowUnknownHeaders() {
    final CSVFormat.Builder builder = CSVFormat.DEFAULT.builder();
    assertTrue(builder.get().getAllowUnknownHeaders());
    assertFalse(builder.setAllowUnknownHeaders(false).get().getAllowUnknownHeaders());
}
```

#### Test code change 2: parser behavior tests

Before:

```java
// no test for unknown header schema validation yet
```

After:

```java
@Test
void givenActualHeaderContainsUnknownColumn_whenUnknownHeadersDisallowed_thenParserFailsFast() {
    final CSVFormat format = CSVFormat.DEFAULT.builder()
            .setHeader("accountId", "tradeDate", "amount")
            .setSkipHeaderRecord(true)
            .setAllowUnknownHeaders(false)
            .get();

    final IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> CSVParser.parse("accountId,tradeDate,ammount\n1,2026-07-01,100\n", format));

    assertTrue(ex.getMessage().contains("ammount"));
}
```

### 8.5 TDD implementation slice

Implement second:

1. failing `CSVFormat.validate()` test for missing schema baseline
2. failing parser test for one unknown header
3. minimal getter + validation + parser helper
4. case-sensitivity tests

## 9. Rule 3: `enforceHeaderOrder`

### 9.1 Why

Current `commons-csv` design is intentionally name-based. Many consumers do not care about column order once header names are available.

Some business flows do care:

- signed template distribution
- spreadsheet upload governance
- integration contract versioning
- downstream systems that compare fixed column order

Without `enforceHeaderOrder=true`, parser accepts files whose header names are correct but whose order signals wrong template version.

Business example:

- approved template: `accountId,tradeDate,amount`
- actual header: `tradeDate,accountId,amount`
- name-based access would still work
- business wants parser to reject file because sender used wrong template version

### 9.2 What

#### Functional description

When caller enables `enforceHeaderOrder`, parser shall reject any effective header whose column order does not exactly match explicit schema baseline order.

#### EARS requirements

- Ubiquitous:
  - The `CSVFormat.Builder` shall allow caller to configure whether header order must match schema baseline order.
- Event-driven:
  - When parser initializes header metadata and `enforceHeaderOrder=true`, the parser shall compare effective header names position-by-position against schema baseline order.
- Event-driven:
  - When `ignoreHeaderCase=true`, the parser shall compare header names case-insensitively while still requiring exact column positions.
- Unwanted behaviour:
  - If `enforceHeaderOrder=true` and effective header order differs from schema baseline order, then the parser shall throw `IllegalArgumentException` during parser initialization.
- Unwanted behaviour:
  - If `enforceHeaderOrder=true` and no explicit schema baseline exists, then `CSVFormat.validate()` shall throw `IllegalArgumentException`.
- Ubiquitous:
  - The parser shall preserve existing behavior when `enforceHeaderOrder=false`.

#### Happy path

Input:

- explicit schema baseline exists
- effective header names and positions match schema baseline

Output:

- parser initializes successfully

#### Boundary conditions

- order check needs explicit schema baseline
- column count mismatch should fail as order violation
- rule should run after missing/duplicate header validation
- if unknown headers are disallowed too, both rules should be satisfiable by same schema baseline

#### Sad path

- same names, wrong order
- same order except one position swapped
- case differs with `ignoreHeaderCase=false`
- caller enables order enforcement without explicit schema baseline

### 9.3 Given / When / Then tests

#### Happy path tests

1. `givenActualHeaderMatchesExplicitSchemaOrder_whenHeaderOrderEnforced_thenParserInitializesSuccessfully`
   - Given CSV first row `accountId,tradeDate,amount`
   - And format uses `setHeader("accountId", "tradeDate", "amount")`
   - And format uses `setSkipHeaderRecord(true)`
   - And format uses `setEnforceHeaderOrder(true)`
   - When parser is created
   - Then parser does not throw

2. `givenIgnoreHeaderCaseEnabledAndActualHeaderMatchesSchemaOrderByCaseInsensitiveComparison_whenHeaderOrderEnforced_thenParserInitializesSuccessfully`
   - Given CSV first row `AccountId,TradeDate,Amount`
   - And explicit schema baseline is lowercase
   - And `ignoreHeaderCase=true`
   - And `enforceHeaderOrder=true`
   - When parser is created
   - Then parser does not throw

#### Sad path tests

3. `givenActualHeaderContainsSameNamesInDifferentOrder_whenHeaderOrderEnforced_thenParserFailsFast`
   - Given CSV first row `tradeDate,accountId,amount`
   - And format uses explicit schema baseline `accountId,tradeDate,amount`
   - And `setSkipHeaderRecord(true)`
   - And `setEnforceHeaderOrder(true)`
   - When parser is created
   - Then `IllegalArgumentException` is thrown
   - And message mentions expected order and actual order

4. `givenActualHeaderMatchesNamesButDiffersOnlyByCaseAndIgnoreHeaderCaseDisabled_whenHeaderOrderEnforced_thenParserFails`
   - Given CSV first row `ACCOUNTID,TRADATE,AMOUNT`
   - And explicit schema baseline `accountId,tradeDate,amount`
   - And `ignoreHeaderCase=false`
   - And `enforceHeaderOrder=true`
   - When parser is created
   - Then `IllegalArgumentException` is thrown

5. `givenHeaderOrderEnforcedWithoutExplicitSchemaBaseline_whenBuildingFormat_thenFormatValidationFails`
   - Given builder uses `setHeader()`
   - And builder uses `setEnforceHeaderOrder(true)`
   - When `get()` is called
   - Then `IllegalArgumentException` is thrown

### 9.4 Most likely code changes

#### Production code change 1: `CSVFormat.Builder` setter

Before:

```java
public Builder setSkipHeaderRecord(final boolean skipHeaderRecord) {
    this.skipHeaderRecord = skipHeaderRecord;
    return this;
}
```

After:

```java
public Builder setSkipHeaderRecord(final boolean skipHeaderRecord) {
    this.skipHeaderRecord = skipHeaderRecord;
    return this;
}

public Builder setEnforceHeaderOrder(final boolean enforceHeaderOrder) {
    this.enforceHeaderOrder = enforceHeaderOrder;
    return this;
}
```

#### Production code change 2: `CSVFormat` getter and validation

Before:

```java
public boolean getSkipHeaderRecord() {
    return skipHeaderRecord;
}
```

After:

```java
public boolean getSkipHeaderRecord() {
    return skipHeaderRecord;
}

public boolean getEnforceHeaderOrder() {
    return enforceHeaderOrder;
}
```

Before:

```java
private void validate() throws IllegalArgumentException {
    // existing static validation
}
```

After:

```java
private void validate() throws IllegalArgumentException {
    // existing static validation
    if (enforceHeaderOrder && (headers == null || headers.length == 0)) {
        throw new IllegalArgumentException(
                "enforceHeaderOrder=true requires explicit schema baseline via CSVFormat.Builder.setHeader(\"...\")");
    }
}
```

#### Production code change 3: `CSVParser.createHeaders()` order validation

Before:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing validation
    }
    validateRequiredHeaders(headerRecord);
    validateUnknownHeaders(headerRecord, formatHeader);
}
```

After:

```java
if (headerRecord != null) {
    boolean observedMissing = false;
    for (int i = 0; i < headerRecord.length; i++) {
        final String header = headerRecord[i];
        // existing validation
    }
    validateRequiredHeaders(headerRecord);
    validateUnknownHeaders(headerRecord, formatHeader);
    validateHeaderOrder(headerRecord, formatHeader);
}
```

Suggested helper:

```java
private void validateHeaderOrder(final String[] headerRecord, final String[] formatHeader) {
    if (!format.getEnforceHeaderOrder()) {
        return;
    }
    if (headerRecord.length != formatHeader.length) {
        throw new IllegalArgumentException(
                "Header order mismatch. Expected " + Arrays.toString(formatHeader) + " but was " + Arrays.toString(headerRecord));
    }
    for (int i = 0; i < formatHeader.length; i++) {
        if (!headerEquals(formatHeader[i], headerRecord[i])) {
            throw new IllegalArgumentException(
                    "Header order mismatch. Expected " + Arrays.toString(formatHeader) + " but was " + Arrays.toString(headerRecord));
        }
    }
}
```

#### Test code change 1: `CSVFormatTest`

Before:

```java
@Test
void testEqualsSkipHeaderRecord() {
    final CSVFormat right = CSVFormat.newFormat('\'').builder().setRecordSeparator(CR).setCommentMarker('#').setEscape('+')
            .setIgnoreSurroundingSpaces(true).setQuote('"').setQuoteMode(QuoteMode.ALL).setNullString("null").setSkipHeaderRecord(true).get();
    final CSVFormat left = right.builder().setSkipHeaderRecord(false).get();

    assertNotEquals(right, left);
}
```

After:

```java
@Test
void testEqualsEnforceHeaderOrder() {
    final CSVFormat right = CSVFormat.DEFAULT.builder()
            .setHeader("accountId", "tradeDate", "amount")
            .setEnforceHeaderOrder(true)
            .get();
    final CSVFormat left = right.builder().setEnforceHeaderOrder(false).get();

    assertNotEquals(right, left);
}
```

#### Test code change 2: parser behavior tests

Before:

```java
// no test for strict header order yet
```

After:

```java
@Test
void givenActualHeaderContainsSameNamesInDifferentOrder_whenHeaderOrderEnforced_thenParserFailsFast() {
    final CSVFormat format = CSVFormat.DEFAULT.builder()
            .setHeader("accountId", "tradeDate", "amount")
            .setSkipHeaderRecord(true)
            .setEnforceHeaderOrder(true)
            .get();

    final IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> CSVParser.parse("tradeDate,accountId,amount\n2026-07-01,ACC-1,100\n", format));

    assertTrue(ex.getMessage().contains("Expected"));
}
```

### 9.5 TDD implementation slice

Implement third:

1. failing `CSVFormat.validate()` test for no explicit schema baseline
2. failing parser test for swapped positions
3. minimal getter + validation + order helper
4. case-sensitivity and count-mismatch tests

## 10. Recommended Test Class Strategy

Two workable strategies:

1. Extend existing classes.
   - `CSVFormatTest` for config validation
   - `CSVParserTest` for parser scenarios
   - Pros: follows current project style
   - Cons: new feature tests get scattered

2. Add focused new test class `CSVStrictHeaderSchemaValidationTest`.
   - Pros: training/demo clarity, easier TDD sequence, cleaner feature narrative
   - Cons: one more test class to maintain

Recommendation for training and TDD:

- keep config-level assertions in `CSVFormatTest`
- create focused parser test class `CSVStrictHeaderSchemaValidationTest`

## 11. Suggested Runtime Validation Order

Inside `CSVParser.createHeaders()`:

1. resolve `headerRecord`
2. run existing missing-header-name validation
3. run existing duplicate-header validation
4. run `requiredHeaders` validation
5. run `allowUnknownHeaders` validation
6. run `enforceHeaderOrder` validation
7. build immutable `Headers`

Reason:

- preserves existing semantics first
- then adds stricter schema checks
- failure messages become easier to interpret

## 12. Suggested Error Message Style

Keep current project style: plain `IllegalArgumentException` with direct message.

Recommended examples:

- `Missing required headers [tradeDate] in [accountId, amount]`
- `Unknown headers [ammount] in [accountId, tradeDate, ammount]`
- `Header order mismatch. Expected [accountId, tradeDate, amount] but was [tradeDate, accountId, amount]`
- `allowUnknownHeaders=false requires explicit schema baseline via CSVFormat.Builder.setHeader("...")`
- `enforceHeaderOrder=true requires explicit schema baseline via CSVFormat.Builder.setHeader("...")`

## 13. Incremental TDD Plan Embedded in Spec

### Step 1: `requiredHeaders`

Write failing tests first:

- missing required header on auto-detected header
- success on explicit header
- case-insensitive success/failure
- invalid static `requiredHeaders` config

Then implement:

- builder field and getter
- `CSVFormat.validate()` for bad `requiredHeaders`
- `CSVParser.createHeaders()` helper

### Step 2: `allowUnknownHeaders`

Write failing tests first:

- unknown actual header fails
- matching actual header passes
- no explicit schema baseline fails at format build
- case-insensitive behavior

Then implement:

- builder field and getter
- `CSVFormat.validate()` static rule
- `CSVParser.createHeaders()` helper

### Step 3: `enforceHeaderOrder`

Write failing tests first:

- swapped header positions fail
- exact order passes
- no explicit schema baseline fails at format build
- case-insensitive order comparison

Then implement:

- builder field and getter
- `CSVFormat.validate()` static rule
- `CSVParser.createHeaders()` helper

## 14. Risks and Review Checklist

### 14.1 Main risks

- accidentally changing default parser behavior
- mixing explicit header baseline with auto-detected header semantics incorrectly
- inconsistent case-sensitive vs case-insensitive comparisons across 3 rules
- writing tests that bypass parser initialization path

### 14.2 Review checklist

- defaults preserve current behavior
- both header sources are covered
- `ignoreHeaderCase` reused consistently
- failure occurs before `CSVRecord` exposure
- static config errors stay in `CSVFormat.validate()`
- runtime data errors stay in `CSVParser.createHeaders()`

## 15. Final recommendation

Implement feature in exactly this order:

1. `requiredHeaders`
2. `allowUnknownHeaders`
3. `enforceHeaderOrder`

Do not start with full matrix implementation. Start with smallest failing test in each stage, then grow coverage.

For first coding pass, most stable approach is:

- add config fields and getters in `CSVFormat`
- add static validation in `CSVFormat.validate()`
- add focused helper methods in `CSVParser`
- keep `CSVRecord` untouched

