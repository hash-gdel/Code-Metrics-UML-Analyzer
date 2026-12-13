package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class SkippedChecksViewTest {

    private Stage stage;

    @Start
    void start(Stage stage) {
        this.stage = stage;

        DiagnosticsView view = new DiagnosticsView(
                List.of(),
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST"));

        stage.setScene(new Scene(view, 800, 600));
        stage.show();
    }

    @Test
    void displaysSkippedChecks(FxRobot robot) {
        ListView<String> checks = robot
                .lookup("#skippedChecksList")
                .queryListView();

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST"),
                List.copyOf(checks.getItems()));
    }

    @Test
    void displaysSkippedChecksCount(FxRobot robot) {
        Label count = robot
                .lookup("#skippedChecksCount")
                .queryAs(Label.class);

        assertEquals("2 skipped", count.getText());
    }

    @Test
    void handlesNoSkippedChecks(FxRobot robot) {
        robot.interact(() ->
                stage.getScene().setRoot(
                        new DiagnosticsView(
                                List.of(),
                                List.of())));

        Label count = robot
                .lookup("#skippedChecksCount")
                .queryAs(Label.class);

        assertEquals("0 skipped", count.getText());

        ListView<String> checks = robot
                .lookup("#skippedChecksList")
                .queryListView();

        assertTrue(checks.getItems().isEmpty());
    }

    @Test
    void skippedChecksDoNotIncreaseDiagnosticCounts(
            FxRobot robot) {

        Label warnings = robot
                .lookup("#warningCount")
                .queryAs(Label.class);

        Label errors = robot
                .lookup("#errorCount")
                .queryAs(Label.class);

        assertEquals("WARNING: 0", warnings.getText());
        assertEquals("ERROR: 0", errors.getText());
    }
}