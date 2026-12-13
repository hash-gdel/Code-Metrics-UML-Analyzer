# Project-Wide Testing and Coverage

## 1. Objective

This document records the project-wide testing strategy,
regression verification and code coverage results collected
for Issue #45.

The objective is to verify the reliability, correctness
and maintainability of the integrated application rather
than pursue an arbitrary coverage percentage.

## 2. Testing Strategy

The project uses JUnit 5 and Maven to execute automated tests
across its seven modules.

Testing includes:

- Unit testing of individual components.
- Integration testing of interactions between components.
- Regression testing to preserve existing behavior.
- Normal, boundary and error-case testing.
- Application and CLI verification.
- JavaFX interface testing.
- Architecture and quality-gate testing.

Refactoring was performed incrementally, with regression
tests used to verify preservation of existing behavior.

## 3. Reproducing the Results

From the root of the repository, run:

### macOS and Linux

    ./mvnw clean verify
### Headless Linux

For environments without a graphical display, install
Xvfb and xauth, then run:

```bash
xvfb-run -a bash ./mvnw clean verify
```

This provides a virtual display for JavaFX and TestFX
tests, consistent with the Azure Linux pipeline.

### Windows

    mvnw.cmd clean verify

Test execution reports are available under:

    <module>/target/surefire-reports/
    <module>/target/failsafe-reports/

JaCoCo coverage reports are generated under:

    <module>/target/site/jacoco/index.html
    <module>/target/site/jacoco/jacoco.xml

Generated reports are not committed to the repository.

## 4. Final Local Verification

Date: December 13, 2026.

Verified main commit: `73fd1d7`, following the merge
of PR #69.

| Result | Value |
|---|---:|
| Total test executions | 1113 |
| Passed | 1113 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Success rate | 100% |

## 5. JaCoCo Coverage by Module

| Module | Tests | Instruction | Branch | Line | Complexity | Method | Class |
|---|---:|---:|---:|---:|---:|---:|---:|
| shared-model | 29 | 79.53% | 78.57% | 76.00% | 56.91% | 56.88% | 80.77% |
| analysis-core | 350 | 91.63% | 81.04% | 90.88% | 73.86% | 93.92% | 100% |
| quality-engine | 355 | 99.96% | 99.61% | 99.83% | 99.56% | 100% | 100% |
| application | 104 | 99.28% | 87.50% | 100% | 92.31% | 100% | 100% |
| cli | 93 | 96.03% | 85.26% | 96.41% | 79.03% | 92.86% | 100% |
| desktop | 164 | 93.65% | 78.50% | 91.72% | 78.86% | 91.11% | 100% |
| reporting | 18 | 95.11% | 97.30% | 94.44% | 89.47% | 84.21% | 100% |

## 6. Combined Project Coverage

| Coverage metric | Result |
|---|---:|
| Instruction | 93.29% |
| Branch | 83.70% |
| Line | 92.02% |
| Complexity | 78.47% |
| Method | 87.84% |
| Class | 95.58% |

Combined coverage is calculated by summing the covered
and missed JaCoCo counters from all seven module reports.

It is not an arithmetic average of module percentages
or a separate cross-module aggregate JaCoCo report.
### Raw JaCoCo Counter Totals

The following counters were extracted from the seven
module-level JaCoCo XML reports.

| Metric | Covered | Missed | Total | Coverage |
|---|---:|---:|---:|---:|
| Instruction | 20428 | 1469 | 21897 | 93.29% |
| Branch | 1582 | 308 | 1890 | 83.70% |
| Line | 4993 | 433 | 5426 | 92.02% |
| Complexity | 1301 | 357 | 1658 | 78.47% |
| Method | 607 | 84 | 691 | 87.84% |
| Class | 108 | 5 | 113 | 95.58% |

Each coverage percentage is calculated as:

    Coverage = Covered / (Covered + Missed) * 100

These raw counters provide reproducible numerical
evidence for the combined project coverage results.

## 7. Quality Engine Regression Testing

PR #63 improved the maintainability and regression
coverage of the quality-engine module.

| Metric | Before | After |
|---|---:|---:|
| Test executions | 318 | 355 |
| Instruction coverage | 98.95% | 99.96% |
| Branch coverage | 92.80% | 99.61% |
| Line coverage | 98.78% | 99.83% |
| Method coverage | 97.92% | 100% |
| Maximum measured method CC | 23 | 7 |
| Maximum measured method LOC | 134 | 59 |

The refactoring preserved existing detection rules
and public interfaces.

See [REFACTORING.md](REFACTORING.md) for the detailed
refactoring decisions and trade-offs.

## 8. Limitations

High coverage does not prove the absence of defects
or guarantee that every possible execution scenario
has been tested.

The shared-model module has the lowest measured line
and method coverage, while additional branch coverage
improvements remain possible in several modules.

Coverage improvements should prioritize meaningful
behavioral tests rather than numerical targets alone.

The coverage figures in this document represent local
Maven verification of commit 73fd1d7.

Successful Azure execution on the coverage development
branch was documented in run 20261213.58, including
inspection of the Linux coverage artifact.

See [AZURE_CI.md](AZURE_CI.md) for CI evidence and
remaining artifact verification.

## 9. Related Documentation

- [Quality Engine](quality-engine/QUALITY_ENGINE.md)
- [Refactoring](REFACTORING.md)
- [Self-Analysis](SELF_ANALYSIS.md)
- [Azure CI](AZURE_CI.md)

Related issues: #45, #47 and #48.