\# Azure Pipelines CI



\## Configuration



\- Java 17 and Maven Wrapper.

\- Ubuntu and Windows hosted agents.

\- Xvfb for Linux JavaFX and TestFX tests.

\- JUnit test results publication.

\- Automatic builds on pushes and pull requests to main.



\## Setup



1\. Create an Azure DevOps project.

2\. Connect the GitHub repository using the Azure Pipelines GitHub App.

3\. Authorize repository access.

4\. Select the existing `azure-pipelines.yml` file.

5\. Run the pipeline.



\## Security



Never commit credentials or access tokens.

Store secrets in Azure DevOps.



\## Local verification



\### Windows



```cmd

mvnw.cmd -B clean verify

```



\### Linux and macOS



```bash

./mvnw -B clean verify

```



For headless Linux environments with Xvfb installed:



```bash

xvfb-run -a bash ./mvnw -B clean verify

```

