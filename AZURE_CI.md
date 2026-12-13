
# Azure Pipelines CI

## Configuration

- Java 17 and Maven Wrapper.
- Ubuntu and Windows hosted agents.
- Xvfb for headless JavaFX and TestFX tests.
- Automatic builds on pushes and pull requests to main.
- JUnit test results publication.
- JaCoCo coverage publication.
- Downloadable coverage reports for both operating systems.

## Setup

1. Create an Azure DevOps project.
2. Connect the GitHub repository.
3. Authorize repository access.
4. Select the existing azure-pipelines.yml file.
5. Run the pipeline.

## Local verification

Windows:

    mvnw.cmd -B clean verify

Linux:

    xvfb-run -a bash ./mvnw -B clean verify

## Coverage artifacts

Each successful pipeline job publishes its coverage reports:

- coverage-Linux
- coverage-Windows_NT

Individual module reports are available under
target/site/jacoco/index.html.

## Security

Never commit credentials or access tokens.
Store secrets in Azure DevOps.

## Current limitations

Coverage publication and artifact downloads require
verification on Azure.

Full self-analysis gates and release automation
remain pending.
