package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class DiagnosticsViewTest {
    private Stage stage;

    @Start
    void start(Stage stage) {
        this.stage = stage;
        DiagnosticsView view = new DiagnosticsView(
                SampleAnalysis.create().getProject().getDiagnostics());
        stage.setScene(new Scene(view, 800, 400));
        stage.show();
    }
    @Test
    void displaysSampleDiagnostic(FxRobot robot) {
        assertEquals(1, table(robot).getItems().size());
    }
    @Test
    void displaysExpectedColumns(FxRobot robot) {
        assertEquals(List.of("Severity", "Code", "Message"),
                table(robot).getColumns().stream()
                        .map(column -> column.getText())
                        .toList());
    }
    @Test
    void displaysDiagnosticContent(FxRobot robot) {
        assertEquals("INFO", cell(robot, 0, 0));
        assertEquals("PREVIEW_MODE", cell(robot, 0, 1));
        assertEquals("Sample project loaded. Open a Java project folder to begin real analysis.",
                cell(robot, 0, 2));
    }
    @Test
    void displaysWarningsAndErrors(FxRobot robot) {
        List<AnalysisDiagnostic> diagnostics = List.of(
                new AnalysisDiagnostic("WARNING_TEST",
                        DiagnosticSeverity.WARNING,
                        "Warning message",
                        Optional.empty(), Optional.empty()),
                new AnalysisDiagnostic("ERROR_TEST",
                        DiagnosticSeverity.ERROR,
                        "Error message",
                        Optional.empty(), Optional.empty()));

        robot.interact(() -> stage.getScene().setRoot(
                new DiagnosticsView(diagnostics)));

        assertEquals(2, table(robot).getItems().size());
        assertEquals("WARNING", cell(robot, 0, 0));
        assertEquals("ERROR", cell(robot, 1, 0));
    }
    @Test
    void handlesEmptyDiagnostics(FxRobot robot) {
        robot.interact(() -> stage.getScene().setRoot(
                new DiagnosticsView(List.of())));

        assertTrue(table(robot).getItems().isEmpty());
    }
    @Test
    void displaysSampleCounters(FxRobot robot) {
        assertEquals("INFO: 1", counter(robot, "#infoCount"));
        assertEquals("WARNING: 0", counter(robot, "#warningCount"));
        assertEquals("ERROR: 0", counter(robot, "#errorCount"));
    }
    @Test
    void countsMixedDiagnostics(FxRobot robot) {
        List<AnalysisDiagnostic> diagnostics = List.of(
                new AnalysisDiagnostic("W1", DiagnosticSeverity.WARNING,
                        "Warning", Optional.empty(), Optional.empty()),
                new AnalysisDiagnostic("E1", DiagnosticSeverity.ERROR,
                        "Error", Optional.empty(), Optional.empty()),
                new AnalysisDiagnostic("E2", DiagnosticSeverity.ERROR,
                        "Another error", Optional.empty(), Optional.empty()));

        robot.interact(() -> stage.getScene().setRoot(
                new DiagnosticsView(diagnostics)));

        assertEquals("INFO: 0", counter(robot, "#infoCount"));
        assertEquals("WARNING: 1", counter(robot, "#warningCount"));
        assertEquals("ERROR: 2", counter(robot, "#errorCount"));
    }
    private String counter(FxRobot robot, String id) {
        return robot.lookup(id)
                .queryAs(javafx.scene.control.Label.class).getText();
    }
    private TableView<AnalysisDiagnostic> table(FxRobot robot) {
        return robot.lookup("#diagnosticTable").queryTableView();
    }
    private Object cell(FxRobot robot, int row, int column) {
        return table(robot).getColumns()
                .get(column).getCellData(row);
    }
}

