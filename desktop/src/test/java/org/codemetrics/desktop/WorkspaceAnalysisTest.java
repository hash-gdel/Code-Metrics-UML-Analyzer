package org.codemetrics.desktop;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import org.codemetrics.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceAnalysisTest {

    @TempDir
    Path projectDir;

    private WorkspaceView workspace;

    private final AtomicReference<Path> analyzedPath =
            new AtomicReference<>();

    private final AtomicBoolean backgroundExecution =
            new AtomicBoolean(false);

    private final AtomicBoolean shouldFail =
            new AtomicBoolean(false);

    @Start
    void start(Stage stage) {
        workspace = new WorkspaceView(
                SampleAnalysis.create(),
                path -> {
                    analyzedPath.set(path);

                    backgroundExecution.set(
                            !Platform.isFxApplicationThread());

                    if (shouldFail.get()) {
                        throw new IllegalStateException(
                                "Analysis failed");
                    }

                    return createResult(path);
                });

        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }

    @Test
    void analyzesSelectedProjectAndRefreshesWorkspace(
            FxRobot robot) throws Exception {

        robot.interact(() ->
                workspace.analyzeProject(projectDir));

        waitForStatus("RESULT LOADED");

        ListView<?> classes =
                robot.lookup("#classList").queryListView();

        assertTrue(classes.getItems().isEmpty());
        assertEquals(projectDir, analyzedPath.get());
        assertTrue(backgroundExecution.get());
        assertFalse(openButton(robot).isDisabled());
    }

    @Test
    void rejectsInvalidProjectDirectory(FxRobot robot) {
        Path invalid = projectDir.resolve("missing");

        robot.interact(() ->
                workspace.analyzeProject(invalid));

        assertNull(analyzedPath.get());

        assertEquals("FOLDER UNAVAILABLE",
                status(robot).getText());

        assertFalse(openButton(robot).isDisabled());
    }

    @Test
    void preservesPreviousResultWhenAnalysisFails(
            FxRobot robot) throws Exception {

        shouldFail.set(true);

        robot.interact(() ->
                workspace.analyzeProject(projectDir));

        waitForStatus("ANALYSIS FAILED");

        ListView<?> classes =
                robot.lookup("#classList").queryListView();

        assertEquals(3, classes.getItems().size());

        assertFalse(openButton(robot).isDisabled());

        assertNotNull(status(robot).getTooltip());

        assertEquals("Analysis failed",
                status(robot).getTooltip().getText());
    }

    @Test
    void allowsRetryAfterFailedAnalysis(
            FxRobot robot) throws Exception {

        shouldFail.set(true);

        robot.interact(() ->
                workspace.analyzeProject(projectDir));

        waitForStatus("ANALYSIS FAILED");

        shouldFail.set(false);

        robot.interact(() ->
                workspace.analyzeProject(projectDir));

        waitForStatus("RESULT LOADED");

        ListView<?> classes =
                robot.lookup("#classList").queryListView();

        assertTrue(classes.getItems().isEmpty());
        assertFalse(openButton(robot).isDisabled());
    }

    private void waitForStatus(String expected)
            throws Exception {

        WaitForAsyncUtils.waitFor(
                5, TimeUnit.SECONDS,
                () -> WaitForAsyncUtils.asyncFx(() -> {
                    Label label = (Label)
                            workspace.lookup(".status");

                    return expected.equals(label.getText());
                }).get(2, TimeUnit.SECONDS));
    }

    private Label status(FxRobot robot) {
        return robot.lookup(".status")
                .queryAs(Label.class);
    }

    private Button openButton(FxRobot robot) {
        return robot.lookup("#openProjectFolder")
                .queryAs(Button.class);
    }

    private AnalysisResult createResult(Path path) {
        ProjectModel project = new ProjectModel(
                path, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());

        return new AnalysisResult(
                project,
                new MetricsReport(List.of()),
                new QualityReport(List.of(), List.of(), List.of()));
    }
}