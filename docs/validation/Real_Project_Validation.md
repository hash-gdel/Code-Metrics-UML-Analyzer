# Real-Project Validation

## 1. Objective

Validate the analyzer against an external Java project and controlled
fixtures without changing the established metric definitions.

The validation covers metric correctness, quality detection,
architecture analysis, CLI behavior, GUI consistency and reporting.

## 2. External Project

| Property | Value |
|---|---|
| Project | Apache Commons CSV |
| Version | 1.8 |
| Revision | 660f7c9f853092ec8abf5d6c81d260e3c80c2194 |
| Production source files | 12 |
| Production packages | 1 |
| External production dependencies | None |
| Analysis environment | macOS, JDK 17 |

Commons CSV was selected because it provides realistic Java source
code, nontrivial control flow and structural relationships without
requiring external production dependencies.

## 3. Reproduction

Clone the pinned release:

    git clone --branch rel/commons-csv-1.8 --depth 1 \
      https://github.com/apache/commons-csv.git \
      ../validation-projects/commons-csv

Build the analyzer:

    ./mvnw -pl cli -am clean verify

Execute the analysis:

    mkdir -p ../validation-results

    /usr/bin/time -p java -jar \
      cli/target/cli-1.0-SNAPSHOT-standalone.jar \
      ../validation-projects/commons-csv/src/main/java \
      --threshold LONG_METHOD=30 \
      --threshold LONG_PARAMETER_LIST=4 \
      --threshold GOD_CLASS_LOC=200 \
      --threshold GOD_CLASS_CC=30 \
      --threshold GOD_CLASS_CBO=5 \
      --threshold FEATURE_ENVY=3 \
      --threshold MAX_CLASS_CC=35 \
      --severity UNUSED_PRIVATE_MEMBERS=WARNING \
      --html ../validation-results/commons-csv-report.html

The thresholds are exploratory validation settings rather than
universal software quality standards.

## 4. Observed Results

| Indicator | Result |
|---|---:|
| Source files | 12 |
| Type declarations | 15 |
| Metric results | 472 |
| Complete metrics | 446 |
| Partial metrics | 26 |
| Metric completeness | 94.49% |
| Quality findings | 40 |
| Package cycles | 0 |
| Skipped checks | 0 |
| Diagnostic warnings | 2 |
| Diagnostic errors | 23 |
| Real execution time | 0.66 seconds |
| User CPU time | 1.23 seconds |
| System CPU time | 0.08 seconds |

The CLI reported incomplete analysis. The execution time represents
one observed run and is not a scalability benchmark.

## 5. Independent Metric Validation

The original source was inspected independently using the
documented metric conventions.

| Class | Metric | Expected | Observed |
|---|---|---:|---:|
| Assertions | LOC | 9 | 9 |
| Assertions | CC | 3 | 3 |
| Assertions | CBO | 2 | 2 |
| Assertions | LCOM4 | 0 | 0 |
| Assertions | DIT | 0 | 0 |
| Assertions | NOC | 0 | 0 |
| ExtendedBufferedReader | CC | 26 | 26 |
| ExtendedBufferedReader | CBO | 3 | 3 |
| ExtendedBufferedReader | LCOM4 | 2 | 2 |
| ExtendedBufferedReader | DIT | 1 (partial) | 1 (partial) |
| ExtendedBufferedReader | NOC | 0 | 0 |
| Token | CC | 2 | 2 |
| Token | CBO | 3 | 3 |
| Token | LCOM4 | 1 | 1 |
| Token | DIT | 0 | 0 |
| Token | NOC | 0 | 0 |

All representative measurements listed above agree with the
independent inspection.

ExtendedBufferedReader has ten executable declarations and
sixteen decision points, resulting in a class complexity of 26.

Its nine eligible instance methods form two connected components.
The lookAhead method does not access its own class's instance
fields or call its other eligible methods.

Token has two eligible methods connected through shared
instance fields, resulting in LCOM4 equal to one.

## 6. Most Complex Class

The analyzer identified CSVFormat as the most complex class
among complete measurements, with CC equal to 244.

An independent source-token count established 83 executable
declarations and 161 decision points.

Class CC = 83 + 161 = 244.

Grouped switch labels are counted according to the documented
case-group convention. Nested declarations are excluded from
the enclosing class's complexity.

The reported complexity agrees with the independent calculation.
A separate full ranking comparison remains to be recorded.

## 7. Quality Detection

| Finding | Count |
|---|---:|
| Long Method | 6 |
| Long Parameter List | 2 |
| God Class | 2 |
| Feature Envy | 23 |
| Unused Private Members | 3 |
| Maximum Class Complexity | 4 |
| Total | 40 |

Representative findings include:

- CSVFormat.equals: 88 LOC, exceeding the threshold of 30.
- CSVFormat constructor: 18 parameters, exceeding 4.
- CSVFormat: reported LOC 879, CC 244 and CBO 17,
  exceeding all three God Class thresholds.
- CSVFormat.format: six foreign accesses and zero local accesses.
- CSVFormat: class complexity 244, exceeding 35.

The equals method LOC, constructor parameter count, format
access count and class CC were independently checked.

God Class threshold evaluation was checked against the reported
metrics. Its LOC and CBO were not independently recounted in full.

Findings represent heuristic indications rather than definitive
proof of poor design.

## 8. GUI and Reporting

The same external project and quality configuration were
used in the JavaFX desktop application.

Manual inspection confirmed consistency with the CLI results,
including the most complex class and incomplete measurements.

UML and HTML exports were manually checked.

Both interfaces reuse the production analysis service, avoiding
duplicate implementations of parsing and metric calculation.

## 9. Controlled Architecture Validation

The controlled fixture is available under:

    docs/validation/fixtures/controlled/

It contains five classes across three packages.

The ui package depends on database, while database depends on ui.
The architecture policy explicitly forbids ui -> database.

The domain package contains the following inheritance hierarchy:

    Entity <- Person <- Student

Reproduce the analysis:

    java -jar cli/target/cli-1.0-SNAPSHOT-standalone.jar \
      docs/validation/fixtures/controlled/src \
      --rules docs/validation/fixtures/controlled/rules.txt \
      --threshold LONG_METHOD=30 \
      --threshold LONG_PARAMETER_LIST=4 \
      --threshold GOD_CLASS_LOC=200 \
      --threshold GOD_CLASS_CC=30 \
      --threshold GOD_CLASS_CBO=5 \
      --threshold FEATURE_ENVY=3 \
      --threshold MAX_CLASS_CC=35 \
      --severity UNUSED_PRIVATE_MEMBERS=WARNING \
      --html ../validation-results/controlled-report.html

| Indicator | Expected | Observed |
|---|---:|---:|
| Source files | 5 | 5 |
| Classes | 5 | 5 |
| Metric results | 35 | 35 |
| Package cycles | 1 | 1 |
| Skipped checks | 0 | 0 |
| CLI exit code | 1 | 1 |

The analyzer reported an architecture violation and returned
the expected nonzero exit code.

Three quality findings were reported. Detailed finding and
inheritance metric verification remains to be recorded.

## 10. Identified Limitations

### Unicode Escapes

Constants.java and Lexer.java contain Unicode escape sequences.

The analyzer conservatively marks affected file, class and
method LOC measurements as partial.

Long Method and God Class detection refuse to evaluate
incomplete required metrics, producing explicit diagnostics.

The analysis therefore cannot be reported as fully successful.

### External Inheritance

ExtendedBufferedReader extends java.io.BufferedReader.

The complete external superclass hierarchy is not included
in the analyzed project model. Its DIT is therefore partial.

### Heuristic Quality Detection

The unused-member detector identifies the private Assertions
constructor, whose purpose is to prevent instantiation.

The serialVersionUID fields in CSVFormat and CSVRecord are
also reported because serialization uses them without
ordinary source-level references.

These are limitations of static reference-based detection.
The findings should not be treated as automatic removal advice.

Feature Envy may also report legitimate interactions with
standard Java library classes.

### Validation Scope

Only one small external Java project was evaluated.

This establishes representative correctness but does not
demonstrate correctness for every Java construct or performance
on large projects.

## 11. Engineering Decisions

The external project was kept unchanged despite partial
analysis results.

Selecting another project solely to obtain complete metrics
would hide meaningful limitations.

The analyzer preserves uncertainty rather than silently treating
unreliable measurements as valid.

Controlled fixtures complement external validation by providing
deterministic expected results for architecture and inheritance.

No production changes were introduced during this validation.

## 12. Remaining Verification

- Record detailed controlled-fixture metric and finding checks.
- Record the complete class complexity ranking comparison.
- Record actual JAR and Docker smoke-test results.
- Complete final Maven verification and peer review.
- Preserve representative GUI screenshots and export evidence.
