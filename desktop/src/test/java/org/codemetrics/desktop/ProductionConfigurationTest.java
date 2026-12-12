package org.codemetrics.desktop;

import javafx.scene.control.Button;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.AnalysisResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import javax.tools.ToolProvider;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ProductionConfigurationTest extends ApplicationTest {

    @TempDir
    Path directory;

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        new Main().start(stage);

        workspace = (WorkspaceView)
                stage.getScene().getRoot();
    }

    @Test
    void appliesArchitectureRulesAndExternalClasspath()
            throws Exception {

        Path project = Files.createDirectory(
                directory.resolve("project"));

        Path classes = Files.createDirectory(
                directory.resolve("classes"));

        Path external = directory.resolve("Library.java");

        Files.writeString(external, """
                package external;
                public class Library {}
                """);

        assertEquals(0,
                ToolProvider.getSystemJavaCompiler().run(
                        null, null, null,
                        "-d", classes.toString(),
                        external.toString()));

        Path ui = Files.createDirectory(
                project.resolve("ui"));

        Path database = Files.createDirectory(
                project.resolve("database"));

        Files.writeString(
                database.resolve("Repository.java"),
                """
                package database;
                public class Repository {}
                """);

        Files.writeString(
                ui.resolve("Dashboard.java"),
                """
                package ui;

                import database.Repository;
                import external.Library;

                public class Dashboard {
                    Repository repository;
                    Library library;
                }
                """);

        Path rules = directory.resolve("rules.txt");

        Files.writeString(
                rules, "forbid ui -> database");

        ProjectAnalysisConfiguration configuration =
                ProjectAnalysisConfiguration.parse(
                        new QualityCheckSelection(
                                Map.of(
                                        "LONG_METHOD", 50.0,
                                        "LONG_PARAMETER_LIST", 5.0),
                                Map.of()),
                        rules.toString(),
                        classes.toString());

        CountDownLatch completed = new CountDownLatch(1);

        interact(() -> {

            Button open = lookup("#openProjectFolder")
                    .queryButton();

            open.disabledProperty().addListener(
                    (observable, previous, current) -> {
                        if (!current) {
                            completed.countDown();
                        }
                    });

            workspace.analyzeProject(
                    project, configuration);
        });

        assertTrue(completed.await(
                15, TimeUnit.SECONDS));

        interact(() -> {

            AnalysisResult result =
                    workspace.getAnalysisResult();

            assertEquals(
                    2, result.getProject().getClasses().size());

            assertTrue(
                    result.getQuality().getFindings().stream()
                            .anyMatch(finding ->
                                    "FORBIDDEN_DEPENDENCY"
                                            .equals(finding.getFindingId())));

            assertFalse(
                    result.getProject().getDiagnostics().stream()
                            .anyMatch(diagnostic ->
                                    "UNRESOLVED_TYPE"
                                            .equals(diagnostic.getCode())));
        });
    }
}