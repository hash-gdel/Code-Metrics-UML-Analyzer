package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.codemetrics.model.*;
import java.util.List;
import java.util.Optional;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceDiagnosticsTest {
    @Start
    void start(Stage stage) {
        AnalysisResult sample = SampleAnalysis.create();
        AnalysisDiagnostic warning = new AnalysisDiagnostic("QUALITY_WARNING", DiagnosticSeverity.WARNING, "Quality warning", Optional.empty(), Optional.empty());
        QualityReport quality = new QualityReport(List.of(), List.of(), List.of(warning));
        WorkspaceView workspace = new WorkspaceView(new AnalysisResult(sample.getProject(), sample.getMetrics(), quality));
        stage.setScene(new Scene(workspace, 1200, 800));
        stage.show();
    }
    @Test
    void containsDiagnosticsTab(FxRobot robot) {
        assertTrue(tabs(robot).getTabs().stream()
                .anyMatch(t -> t.getText().equals("Diagnostics")));
    }
    @Test
    void displaysDiagnosticsWhenSelected(FxRobot robot) {
        TabPane tabs = tabs(robot);
        Tab diagnostics = tabs.getTabs().stream()
                .filter(t -> t.getText().equals("Diagnostics"))
                .findFirst().orElseThrow();

        robot.interact(() ->
                tabs.getSelectionModel().select(diagnostics));

        TableView<AnalysisDiagnostic> table =
                robot.lookup("#diagnosticTable").queryTableView();

        assertEquals(2, table.getItems().size());
        assertEquals("QUALITY_WARNING", table.getItems().get(1).getCode());
        Label count = robot.lookup("#dashboardDiagnosticsCount").queryAs(Label.class);
        assertEquals(table.getItems().size(), Integer.parseInt(count.getText()));
        assertEquals("PREVIEW_MODE",
                table.getItems().get(0).getCode());
    }
    @Test
    void diagnosticsTabCannotBeClosed(FxRobot robot) {
        Tab diagnostics = tabs(robot).getTabs().stream()
                .filter(t -> t.getText().equals("Diagnostics"))
                .findFirst().orElseThrow();

        assertFalse(diagnostics.isClosable());
    }
    private TabPane tabs(FxRobot robot) {
        return robot.lookup("#workspaceTabs")
                .queryAs(TabPane.class);
    }
}
