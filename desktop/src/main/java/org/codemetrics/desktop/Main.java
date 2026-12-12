package org.codemetrics.desktop;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import org.codemetrics.analysis.JavaPlantUmlExporter;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        UmlExportService umlExportService =
                new UmlExportService(
                        new JavaPlantUmlExporter());

        WorkspaceView workspace = new WorkspaceView(
                SampleAnalysis.create(),
                path -> {
                    throw new IllegalStateException(
                            "Analysis service is not connected.");
                },
                umlExportService);

        Scene scene = new Scene(workspace, 1200, 800);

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