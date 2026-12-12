package org.codemetrics.desktop;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;

import org.codemetrics.model.AnalysisResult;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Function;

public class WorkspaceView extends BorderPane {

    private AnalysisResult result;

    private final Function<Path, AnalysisResult> analysisService;

    private final Label status = new Label("PREVIEW MODE");
    private final Label version = new Label("Java 17  |  Sample project");
    private final Button openFolder = new Button("Open project folder");

    public WorkspaceView(AnalysisResult result) {
        this(result, path -> {
            throw new IllegalStateException(
                    "Analysis service is not connected.");
        });
    }

    public WorkspaceView(
            AnalysisResult result,
            Function<Path, AnalysisResult> analysisService) {

        this.analysisService = Objects.requireNonNull(analysisService);

        setPadding(new Insets(24));
        setTop(createHeader());
        setAnalysisResult(result);
    }

    public void setAnalysisResult(AnalysisResult result) {
        this.result = Objects.requireNonNull(result);
        setCenter(createOverview());
    }

    public void analyzeProject(Path path) {
        if (openFolder.isDisabled()) {
            return;
        }

        if (path == null || !Files.isDirectory(path)
                || !Files.isReadable(path)) {
            status.setText("FOLDER UNAVAILABLE");
            return;
        }

        status.setText("ANALYZING...");
        status.setTooltip(null);
        openFolder.setDisable(true);

        Task<AnalysisResult> task = new Task<>() {
            @Override
            protected AnalysisResult call() {
                return Objects.requireNonNull(
                        analysisService.apply(path));
            }
        };

        task.setOnSucceeded(event -> {
            setAnalysisResult(task.getValue());

            status.setText("RESULT LOADED");
            version.setText("Java 17  |  " + path);
            version.setTooltip(new Tooltip(path.toString()));

            openFolder.setDisable(false);
        });

        task.setOnFailed(event -> {
            status.setText("ANALYSIS FAILED");

            Throwable error = task.getException();

            if (error != null) {
                String message = error.getMessage() != null
                        ? error.getMessage()
                        : error.getClass().getSimpleName();

                status.setTooltip(new Tooltip(message));
            }

            openFolder.setDisable(false);
        });

        Thread worker = new Thread(task, "project-analysis");
        worker.setDaemon(true);
        worker.start();
    }

    private VBox createHeader() {
        Label logo = new Label("CM");
        logo.getStyleClass().add("brand-logo");

        Label title = new Label("Code Metrics & UML Analyzer");
        title.getStyleClass().add("app-title");

        Label subtitle = new Label("SOURCE INTELLIGENCE WORKSPACE");
        subtitle.getStyleClass().add("subtitle");

        VBox branding = new VBox(5, title, subtitle);
        HBox brand = new HBox(15, logo, branding);
        brand.setAlignment(Pos.CENTER_LEFT);

        status.getStyleClass().add("status");
        version.getStyleClass().add("version");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        openFolder.setId("openProjectFolder");

        openFolder.setOnAction(event -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Open project folder");

            File folder = chooser.showDialog(getScene().getWindow());

            if (folder != null) {
                analyzeProject(folder.toPath());
            }
        });

        HBox information = new HBox(
                12, status, openFolder, spacer, version);

        information.setAlignment(Pos.CENTER_LEFT);

        Region divider = new Region();
        divider.getStyleClass().add("header-divider");

        VBox header = new VBox(18, brand, divider, information);
        header.getStyleClass().add("header");

        return header;
    }

    private VBox createOverview() {
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>(
                result.getProject().getDiagnostics());

        diagnostics.addAll(
                result.getQuality().getDiagnostics());

        long packages = result.getProject().getClasses().stream()
                .map(ClassInfo::getPackageName)
                .distinct()
                .count();

        Label title = new Label("Project overview");
        title.getStyleClass().add("section-title");

        Label description = new Label(
                "Structural insights into your Java codebase.");

        description.getStyleClass().add("section-description");

        HBox cards = new HBox(16,
                createCard(
                        "Classes",
                        result.getProject().getClasses().size(),
                        "Discovered types", "indigo"),
                createCard(
                        "Packages", packages,
                        "Source organization", "blue"),
                createCard(
                        "Metrics",
                        result.getMetrics().getValues().size(),
                        "Metric values available", "teal"),
                createCard(
                        "Diagnostics", diagnostics.size(),
                        "Analysis messages", "amber"));

        VBox heading = new VBox(5, title, description);
        VBox overview = new VBox(18, heading, cards);

        overview.setPadding(new Insets(24, 0, 0, 0));

        ProjectExplorerView explorer =
                new ProjectExplorerView(result.getProject());

        explorer.setId("projectExplorer");

        Label placeholder = new Label("UML visualization");
        placeholder.getStyleClass().add("panel-title");

        UmlDiagramView diagram =
                new UmlDiagramView(result.getProject());

        RelationshipView relationships =
                new RelationshipView(result.getProject());

        explorer.setOnClassesChanged(classes -> {
            diagram.setClasses(classes);
            relationships.setClasses(classes);
        });

        VBox umlPanel = new VBox(
                12, placeholder, diagram,
                new Separator(), relationships);

        VBox.setVgrow(diagram, Priority.ALWAYS);
        umlPanel.getStyleClass().add("workspace-panel");
        HBox.setHgrow(umlPanel, Priority.ALWAYS);

        MetricsView metricsView =
                new MetricsView(result.getMetrics());

        metricsView.getStyleClass().add("workspace-panel");

        Tab umlTab = new Tab("UML", umlPanel);
        umlTab.setClosable(false);

        Tab metricsTab = new Tab("Metrics", metricsView);
        metricsTab.setClosable(false);

        DiagnosticsView diagnosticsView =
                new DiagnosticsView(diagnostics);

        diagnosticsView.getStyleClass().add("workspace-panel");

        Tab diagnosticsTab =
                new Tab("Diagnostics", diagnosticsView);

        diagnosticsTab.setClosable(false);

        TabPane tabs =
                new TabPane(umlTab, metricsTab, diagnosticsTab);

        tabs.setId("workspaceTabs");
        HBox.setHgrow(tabs, Priority.ALWAYS);

        HBox workspace = new HBox(18, explorer, tabs);
        VBox.setVgrow(workspace, Priority.ALWAYS);

        overview.getChildren().add(workspace);

        return overview;
    }

    private VBox createCard(
            String name, long value,
            String description, String accent) {

        Label label = new Label(name);
        label.getStyleClass().add("metric-label");

        Label number = new Label(String.valueOf(value));

        if ("Diagnostics".equals(name)) {
            number.setId("dashboardDiagnosticsCount");
        }

        number.getStyleClass().add("metric-value");

        Label details = new Label(description);
        details.getStyleClass().add("metric-description");

        Region indicator = new Region();
        indicator.getStyleClass().addAll("indicator", accent);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox heading = new HBox(label, spacer, indicator);
        heading.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, heading, number, details);

        card.getStyleClass().add("metric-card");
        card.setPrefWidth(240);
        card.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(card, Priority.ALWAYS);

        return card;
    }
}






