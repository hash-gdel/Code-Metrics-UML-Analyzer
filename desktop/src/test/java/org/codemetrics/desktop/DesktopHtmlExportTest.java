package org.codemetrics.desktop;

import javafx.scene.control.Button;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DesktopHtmlExportTest extends ApplicationTest {

    @TempDir
    Path directory;

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        new Main().start(stage);

        workspace = (WorkspaceView)
                stage.getScene().getRoot();
    }

    private Button findButton(String id) {

        workspace.applyCss();
        workspace.layout();

        Button button = (Button)
                workspace.lookup("#" + id);

        assertNotNull(button,
                "Missing workspace button: " + id);

        return button;
    }

    @Test
    void disablesReportExportInPreviewMode() {

        interact(() -> assertTrue(
                findButton("exportReportButton")
                        .isDisabled()));
    }

    @Test
    void exportsRealAnalysisResult() throws Exception {

        Files.writeString(
                directory.resolve("Customer.java"),
                """
                class Customer {
                    void update(int a, int b) {}
                }
                """);

        QualityCheckSelection configuration =
                new QualityCheckSelection(
                        Map.of("LONG_PARAMETER_LIST", 1.0),
                        Map.of());

        CountDownLatch completed =
                new CountDownLatch(1);

        interact(() -> {

            findButton("openProjectFolder")
                    .disabledProperty()
                    .addListener((obs, oldValue, newValue) -> {

                        if (!newValue) {
                            completed.countDown();
                        }
                    });

            workspace.analyzeProject(
                    directory, configuration);
        });

        assertTrue(
                completed.await(30, TimeUnit.SECONDS),
                "Project analysis did not complete");

        Path report = directory.resolve("report.html");

        interact(() -> {

            assertFalse(
                    findButton("exportReportButton")
                            .isDisabled());

            assertDoesNotThrow(
                    () -> workspace.exportHtml(report));
        });

        assertTrue(Files.isRegularFile(report));

        String html = Files.readString(report);

        assertTrue(html.contains("Customer"));
        assertTrue(html.contains("LONG_PARAMETER_LIST"));
        assertTrue(html.contains("LONG_METHOD"));
        assertFalse(html.contains("StudentService"));
    }
}