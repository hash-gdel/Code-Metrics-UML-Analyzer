# Azure Pipelines CI

## Configuration

- Java 17 and Maven Wrapper.
- Ubuntu and Windows hosted agents.
- Xvfb for headless JavaFX and TestFX tests.
- Automatic builds on pushes and pull requests to main.
- Surefire and Failsafe JUnit test publication.
- JaCoCo coverage publication.

## Quality Gate

The Linux job analyzes quality-engine production sources
using the standalone CLI.

- Maximum class CC: 35.
- Current measured maximum: 34.
- Mandatory severity: ERROR.
- Architecture rules: config/self-analysis.rules.
- Empty projects cannot pass mandatory CLI checks.
- Nonzero CLI exit codes fail the quality gate.

The threshold applies only to our CI policy.
External users configure their own thresholds.

## Artifacts

- coverage-Linux
- coverage-Windows_NT
- self-analysis
- standalone-cli

The standalone CLI publication job depends on successful
Linux and Windows verification and the mandatory quality gate.

## Verified Coverage Results

Azure run 20261213.58:

- Linux: passed.
- Windows: passed.
- Tests passed: 100%.
- Reported coverage: 91.86%.
- Linux coverage artifact downloaded and inspected.

These results represent the coverage development branch,
not the final integrated revision.

## Local Verification

Windows:

    mvnw.cmd -B clean verify

Linux:

    xvfb-run -a bash ./mvnw -B clean verify

## Security

Never commit credentials or access tokens.
Store secrets securely in Azure DevOps.

## Remaining Verification

- Windows coverage artifact download.
- Updated quality gate execution on Azure.
- Standalone CLI artifact publication and download.
- Final integrated main verification.

## Limitations

- Self-analysis enforcement currently covers quality-engine.
- Full-project quality enforcement remains pending.
- Native installers and automatic pre-release publication
  are deferred.
- Separate Build, Test, Quality and Package stages
  are not fully implemented.
- Maven dependency caching is deferred.