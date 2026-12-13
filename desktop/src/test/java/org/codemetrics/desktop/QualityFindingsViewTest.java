package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.application.AnalysisService;
import org.codemetrics.model.*;
import org.codemetrics.quality.DefaultQualityEngine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class QualityFindingsViewTest extends ApplicationTest {

    @TempDir
    Path directory;

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        workspace = new WorkspaceView(
                SampleAnalysis.create());

        stage.setScene(
                new Scene(workspace, 1200, 800));

        stage.show();
    }

    @Test
    void displaysRealQualityFindingWithLocation()
            throws Exception {

        Files.writeString(
                directory.resolve("Example.java"),
                """
                class Example {
                    void work(int a, int b) {}
                }
                """);

        AnalysisService service = new AnalysisService(
                new JavaProjectAnalyzer(),
                new JavaMetricsEngine(),
                new DefaultQualityEngine());

        AnalysisResult result = service.analyze(
                directory,
                List.of(),
                List.of(),
                Map.of("LONG_PARAMETER_LIST", 1.0),
                Map.of("LONG_PARAMETER_LIST",
                        FindingSeverity.ERROR));

        interact(() -> {

            workspace.setAnalysisResult(result);

            TabPane tabs = (TabPane)
                    workspace.lookup("#workspaceTabs");

            tabs.getSelectionModel().select(2);

            TableView<?> table = (TableView<?>)
                    tabs.getTabs().get(2).getContent()
                            .lookup("#qualityFindingsTable");

            assertNotNull(table);
            assertEquals(1, table.getItems().size());

            QualityFinding finding = (QualityFinding)
                    table.getItems().get(0);

            assertEquals("LONG_PARAMETER_LIST",
                    finding.getFindingId());

            assertEquals(FindingSeverity.ERROR,
                    finding.getSeverity());

            assertTrue(
                    table.getColumns().get(3)
                            .getCellData(0).toString()
                            .contains("Example.java"));
        });
    }
}