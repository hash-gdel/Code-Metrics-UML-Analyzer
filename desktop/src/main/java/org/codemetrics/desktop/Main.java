package org.codemetrics.desktop;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.codemetrics.analysis.JavaProjectAnalyzer;
import org.codemetrics.analysis.JavaMetricsEngine;
import org.codemetrics.analysis.JavaPlantUmlExporter;
import org.codemetrics.application.AnalysisService;
import org.codemetrics.quality.DefaultQualityEngine;

import java.util.List;

public class Main extends Application {

    public static WorkspaceView createWorkspace() {

        AnalysisService service = new AnalysisService(
                new JavaProjectAnalyzer(),
                new JavaMetricsEngine(),
                new DefaultQualityEngine()
        );

        UmlExportService umlExportService =
                new UmlExportService(
                        new JavaPlantUmlExporter());

        return new WorkspaceView(
                SampleAnalysis.create(),

                (path, configuration) -> service.analyze(
                        path,
                        List.of(),
                        List.of(),
                        configuration.getThresholds(),
                        configuration.getSeverities()
                ),

                umlExportService
        );
    }

    @Override
    public void start(Stage stage) {

        WorkspaceView workspace = createWorkspace();

        Scene scene = new Scene(
                workspace, 1200, 800);

        scene.getStylesheets().add(
                getClass()
                        .getResource("/workspace.css")
                        .toExternalForm());

        stage.setTitle("Code Metrics & UML Analyzer");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}