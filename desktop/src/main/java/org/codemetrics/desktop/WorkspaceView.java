package org.codemetrics.desktop;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.TextAlignment;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import org.codemetrics.api.HtmlReporter;
import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.AnalysisResult;
import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.BiFunction;

public class WorkspaceView extends BorderPane {

    private AnalysisResult result;

    private ProjectExplorerView explorer;

    private UmlDiagramView diagram;

    private final UmlPngExporter pngExporter =
            new UmlPngExporter();

    private final BiFunction<
            Path, ProjectAnalysisConfiguration, AnalysisResult>
            analysisService;

    private final UmlExportService umlExportService;

    private HtmlReporter htmlReporter;

    private final boolean configurationEnabled;

    private final Label status =
            new Label("PREVIEW MODE");

    private final Label version =
            new Label("Java 17  |  Sample project");

    private final Button openFolder =
            new Button("Open project folder");

    public WorkspaceView(AnalysisResult result) {

        this(result, path -> {
            throw new IllegalStateException(
                    "Analysis service is not connected.");
        });
    }

    public WorkspaceView(
            AnalysisResult result,
            Function<Path, AnalysisResult> analysisService) {

        this(result, analysisService, null);
    }

    public WorkspaceView(
            AnalysisResult result,
            Function<Path, AnalysisResult> analysisService,
            UmlExportService umlExportService) {

        this(
                result,
                adapt(analysisService),
                umlExportService,
                false);
    }

    public WorkspaceView(
            AnalysisResult result,
            BiFunction<Path, QualityCheckSelection,
                    AnalysisResult> analysisService,
            UmlExportService umlExportService) {

        this(
                result,
                adaptQuality(analysisService),
                umlExportService,
                true);
    }

    public static WorkspaceView configured(
            AnalysisResult result,
            BiFunction<Path, ProjectAnalysisConfiguration,
                    AnalysisResult> analysisService,
            UmlExportService umlExportService) {

        return new WorkspaceView(
                result,
                analysisService,
                umlExportService,
                true);
    }

    private WorkspaceView(
            AnalysisResult result,
            BiFunction<Path, ProjectAnalysisConfiguration,
                    AnalysisResult> analysisService,
            UmlExportService umlExportService,
            boolean configurationEnabled) {

        this.analysisService =
                Objects.requireNonNull(analysisService);

        this.umlExportService = umlExportService;

        this.configurationEnabled =
                configurationEnabled;

        setPadding(new Insets(14));
        setTop(createHeader());
        setAnalysisResult(result);
    }

    private static BiFunction<
            Path, ProjectAnalysisConfiguration, AnalysisResult>
            adapt(Function<Path, AnalysisResult> service) {

        Objects.requireNonNull(service);

        return (path, configuration) ->
                service.apply(path);
    }

    private static BiFunction<
            Path, ProjectAnalysisConfiguration, AnalysisResult>
            adaptQuality(
                    BiFunction<Path, QualityCheckSelection,
                            AnalysisResult> service) {

        Objects.requireNonNull(service);

        return (path, configuration) ->
                service.apply(path, configuration.quality());
    }

    AnalysisResult getAnalysisResult() {
        return result;
    }

    public void setAnalysisResult(AnalysisResult result) {

        this.result = Objects.requireNonNull(result);

        setCenter(createOverview());
    }

    public void setHtmlReporter(HtmlReporter htmlReporter) {

        this.htmlReporter =
                Objects.requireNonNull(htmlReporter);

        setAnalysisResult(result);
    }

    public void analyzeProject(Path path) {

        if (!canAnalyze(path)) {
            return;
        }

        if (!configurationEnabled) {

            analyzeProject(
                    path,
                    new QualityCheckSelection(
                            Map.of(), Map.of()));

            return;
        }

        QualityConfigurationDialog dialog =
                new QualityConfigurationDialog();

        if (getScene() != null
                && getScene().getWindow() != null) {

            dialog.initOwner(
                    getScene().getWindow());
        }

        dialog.showAndWait().ifPresent(selection ->
                dialog.getProjectConfiguration()
                        .ifPresent(configuration ->
                                analyzeProject(
                                        path, configuration)));
    }

    private boolean canAnalyze(Path path) {

        if (openFolder.isDisabled()) {
            return false;
        }

        if (path == null
                || !Files.isDirectory(path)
                || !Files.isReadable(path)) {

            status.setText("FOLDER UNAVAILABLE");
            status.setTooltip(null);

            return false;
        }

        return true;
    }

    public void analyzeProject(
            Path path,
            QualityCheckSelection configuration) {

        analyzeProject(
                path,
                new ProjectAnalysisConfiguration(
                        configuration,
                        List.of(),
                        List.of()));
    }

    public void analyzeProject(
            Path path,
            ProjectAnalysisConfiguration configuration) {

        Objects.requireNonNull(configuration);

        if (!canAnalyze(path)) {
            return;
        }

        status.setText("ANALYZING...");
        status.setTooltip(null);
        openFolder.setDisable(true);

        Task<AnalysisResult> task = new Task<>() {

            @Override
            protected AnalysisResult call() {

                return Objects.requireNonNull(
                        analysisService.apply(
                                path, configuration));
            }
        };

        task.setOnSucceeded(event -> {

            try {

                setAnalysisResult(task.getValue());

                status.setText("RESULT LOADED");

                version.setText(
                        "Java 17  |  " + path);

                version.setTooltip(
                        new Tooltip(path.toString()));

            } finally {

                openFolder.setDisable(false);
            }
        });

        task.setOnFailed(event -> {

            status.setText("ANALYSIS FAILED");

            Throwable error = task.getException();

            if (error != null) {

                String message =
                        error.getMessage() != null
                                ? error.getMessage()
                                : error.getClass()
                                        .getSimpleName();

                status.setTooltip(
                        new Tooltip(message));
            }

            openFolder.setDisable(false);
        });

        task.setOnCancelled(event -> {

            status.setText("ANALYSIS CANCELLED");

            openFolder.setDisable(false);
        });

        Thread worker =
                new Thread(task, "project-analysis");

        worker.setDaemon(true);
        worker.start();
    }

    public void exportUml(Path destination)
            throws IOException {

        if (umlExportService == null) {

            throw new IllegalStateException(
                    "UML export service is not configured.");
        }

        umlExportService.export(
                result.getProject(),
                explorer.getSelectedPackageFilter(),
                destination);
    }

    public void exportPng(Path destination)
            throws IOException {

        if (diagram == null || openFolder.isDisabled()) {

            throw new IllegalStateException(
                    "The UML diagram is unavailable.");
        }

        pngExporter.write(diagram, destination);
    }

    public void exportHtml(Path destination)
            throws IOException {

        if (htmlReporter == null) {

            throw new IllegalStateException(
                    "HTML reporter is not configured.");
        }

        if (!"RESULT LOADED".equals(status.getText())
                || openFolder.isDisabled()) {

            throw new IllegalStateException(
                    "Load a real project before exporting.");
        }

        htmlReporter.write(result, destination);
    }

    private void choosePngDestination() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Export UML image");
        chooser.setInitialFileName("diagram.png");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PNG images (*.png)", "*.png"));

        File destination = chooser.showSaveDialog(
                getScene().getWindow());

        if (destination == null) {
            return;
        }

        try {

            exportPng(destination.toPath());

            showExportSuccess(
                    "UML image generated successfully",
                    destination);

        } catch (IOException | RuntimeException e) {

            showExportError(
                    "Unable to export UML image", e);
        }
    }

    private void chooseHtmlDestination() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Export HTML report");
        chooser.setInitialFileName("report.html");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "HTML reports (*.html)", "*.html"));

        File destination = chooser.showSaveDialog(
                getScene().getWindow());

        if (destination == null) {
            return;
        }

        try {

            exportHtml(destination.toPath());

            showExportSuccess(
                    "HTML report generated successfully",
                    destination);

        } catch (IOException | RuntimeException e) {

            showExportError(
                    "Unable to export HTML report", e);
        }
    }

    private void chooseUmlDestination() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Export UML diagram");
        chooser.setInitialFileName("diagram.puml");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PlantUML files (*.puml)",
                        "*.puml"));

        File destination = chooser.showSaveDialog(
                getScene().getWindow());

        if (destination == null) {
            return;
        }

        try {

            exportUml(destination.toPath());

        } catch (IOException | RuntimeException e) {

            showExportError(
                    "Unable to export UML diagram", e);
        }
    }

    private void showExportSuccess(
            String message, File destination) {

        Alert alert =
                new Alert(Alert.AlertType.INFORMATION);

        if (getScene() != null
                && getScene().getWindow() != null) {

            alert.initOwner(getScene().getWindow());
        }

        alert.setTitle("Export successful");

        alert.setHeaderText(message);

        alert.setContentText(
                destination.getAbsolutePath());

        alert.showAndWait();
    }

    private void showExportError(
            String header, Exception exception) {

        Alert alert =
                new Alert(Alert.AlertType.ERROR);

        if (getScene() != null
                && getScene().getWindow() != null) {

            alert.initOwner(getScene().getWindow());
        }

        alert.setTitle("Export error");

        alert.setHeaderText(header);

        alert.setContentText(
                exception.getMessage() != null
                        ? exception.getMessage()
                        : exception.getClass().getSimpleName());

        alert.showAndWait();
    }

    private VBox createHeader() {

        SVGPath mark = new SVGPath();

        mark.setContent(
                "M16 4L28 11V21L16 28L4 21V11Z "
                        + "M4 11L16 18L28 11 "
                        + "M16 18V28 "
                        + "M10 7.5L22 14.5V24");

        mark.getStyleClass().add("brand-mark");

        StackPane logo = new StackPane(mark);

        logo.getStyleClass().add("brand-logo");

        Label title =
                new Label("Code Metrics & UML Analyzer");

        title.getStyleClass().add("app-title");

        Label subtitle = new Label(
                "JAVA / SOURCE INTELLIGENCE WORKSPACE");

        subtitle.getStyleClass().add("subtitle");

        HBox brand = new HBox(
                10, logo,
                new VBox(3, title, subtitle));

        brand.setAlignment(Pos.CENTER_LEFT);

        status.getStyleClass().add("status");
        version.getStyleClass().add("version");
        version.setMaxWidth(220);

        Region spacer = new Region();

        HBox.setHgrow(spacer, Priority.ALWAYS);

        openFolder.setId("openProjectFolder");

        openFolder.setOnAction(event -> {

            DirectoryChooser chooser =
                    new DirectoryChooser();

            chooser.setTitle("Open project folder");

            File folder = chooser.showDialog(
                    getScene().getWindow());

            if (folder != null) {

                analyzeProject(folder.toPath());
            }
        });

        VBox state = new VBox(3, status, version);

        state.setAlignment(Pos.CENTER_RIGHT);

        HBox toolbar = new HBox(
                12, brand, spacer, state, openFolder);

        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(toolbar);

        header.getStyleClass().addAll(
                "header", "compact-header");

        return header;
    }

    private VBox createOverview() {

        List<AnalysisDiagnostic> diagnostics =
                new ArrayList<>(
                        result.getProject()
                                .getDiagnostics());

        diagnostics.addAll(
                result.getQuality().getDiagnostics());

        long packages = result.getProject()
                .getClasses().stream()
                .map(ClassInfo::getPackageName)
                .distinct()
                .count();

        Label eyebrow =
                new Label("01 / PROJECT WORKSPACE");

        eyebrow.getStyleClass().add("eyebrow");

        Label title =
                new Label("Project architecture");

        title.getStyleClass().add("section-title");

        Label description = new Label(
                "Navigate your codebase. "
                        + "Understand how everything connects.");

        description.getStyleClass().add(
                "section-description");

        VBox heading = new VBox(
                3, eyebrow, title, description);

        HBox cards = new HBox(
                10,
                createCard(
                        "Classes",
                        result.getProject().getClasses().size(),
                        "Discovered types", "indigo", "C"),

                createCard(
                        "Packages",
                        packages,
                        "Source organization", "blue", "P"),

                createCard(
                        "Metrics",
                        result.getMetrics().getValues().size(),
                        "Metric values available", "teal", "M"),

                createCard(
                        "Diagnostics",
                        diagnostics.size(),
                        "Analysis messages", "amber", "!"));

        VBox overview = new VBox(
                10, heading, cards);

        overview.setPadding(
                new Insets(12, 0, 0, 0));

        explorer = new ProjectExplorerView(
                result.getProject());

        explorer.setId("projectExplorer");

        ClassInspectorView inspector =
                new ClassInspectorView(
                        result.getProject());

        Label diagramTitle =
                new Label("Structure map");

        diagramTitle.getStyleClass().add(
                "panel-title");

        Label diagramDescription =
                new Label("Class-level relationships");

        diagramDescription.getStyleClass().add(
                "section-description");

        UmlDiagramView currentDiagram =
                new UmlDiagramView(result.getProject());

        diagram = currentDiagram;

        RelationshipView relationships =
                new RelationshipView(result.getProject());

        explorer.setOnClassesChanged(classes -> {

            currentDiagram.setClasses(classes);
            relationships.setClasses(classes);
        });

        explorer.setOnClassSelected(info -> {

            inspector.showClass(info);

            currentDiagram.selectClass(
                    info == null
                            ? null
                            : info.getQualifiedName());
        });

        currentDiagram.setOnClassSelected(
                explorer::selectClass);

        Button packageGraphButton =
                new Button("Package Graph");

        packageGraphButton.setId("packageGraphButton");

        packageGraphButton.setTooltip(new Tooltip(
                "Show package dependencies and detected cycles"));

        packageGraphButton.disableProperty().bind(
                openFolder.disabledProperty());

        packageGraphButton.setOnAction(
                event -> showPackageGraph());

        Button exportButton =
                new Button("Export UML");

        exportButton.setId("exportUmlButton");

        exportButton.setTooltip(new Tooltip(
                "Export all classes in the selected package; "
                        + "text search does not restrict export."));

        if (umlExportService == null) {

            exportButton.setDisable(true);

        } else {

            exportButton.disableProperty().bind(
                    openFolder.disabledProperty());
        }

        exportButton.setOnAction(
                event -> chooseUmlDestination());

        Button pngButton =
                new Button("Export PNG");

        pngButton.setId("exportPngButton");

        pngButton.setTooltip(new Tooltip(
                "Save the displayed UML diagram as an image"));

        pngButton.disableProperty().bind(
                openFolder.disabledProperty());

        pngButton.setOnAction(
                event -> choosePngDestination());

        Button reportButton =
                new Button("Export Report");

        reportButton.setId("exportReportButton");

        reportButton.setTooltip(
                new Tooltip(
                        "Export the complete analysis as HTML"));

        if (htmlReporter == null) {

            reportButton.setDisable(true);

        } else {

            reportButton.disableProperty().bind(
                    openFolder.disabledProperty().or(
                            status.textProperty()
                                    .isNotEqualTo("RESULT LOADED")));
        }

        reportButton.setOnAction(
                event -> chooseHtmlDestination());

        Region spacer = new Region();

        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox diagramToolbar = new HBox(
                10,
                new VBox(
                        3, diagramTitle, diagramDescription),
                spacer,
                packageGraphButton,
                reportButton,
                exportButton,
                pngButton);

        diagramToolbar.setAlignment(Pos.CENTER_LEFT);

        VBox umlPanel = new VBox(
                8, diagramToolbar, currentDiagram,
                new Separator(), relationships);

        VBox.setVgrow(currentDiagram, Priority.ALWAYS);

        umlPanel.getStyleClass().addAll(
                "workspace-panel", "architecture-panel");

        MetricsView metricsView =
                new MetricsView(result.getMetrics(), result.getProject().getClasses().stream().map(ClassInfo::getQualifiedName).toList());

        metricsView.getStyleClass().add(
                "workspace-panel");

        DiagnosticsView diagnosticsView =
                new DiagnosticsView(
                        diagnostics,
                        result.getQuality().getSkippedChecks());

        diagnosticsView.getStyleClass().add(
                "workspace-panel");

        diagnosticsView.getChildren().add(
                new QualityFindingsView(
                        result.getQuality().getFindings()));

        Tab umlTab = new Tab("UML", umlPanel);

        Tab metricsTab = new Tab(
                "Metrics", metricsView);

        Tab diagnosticsTab = new Tab(
                "Diagnostics", diagnosticsView);

        umlTab.setClosable(false);
        metricsTab.setClosable(false);
        diagnosticsTab.setClosable(false);

        TabPane tabs = new TabPane(
                umlTab, metricsTab, diagnosticsTab);

        tabs.setId("workspaceTabs");
        tabs.setFocusTraversable(false);
        tabs.setMinWidth(0);

        WorkspaceNavigation navigation =
                new WorkspaceNavigation(tabs);

        BorderPane.setMargin(
                navigation, new Insets(12, 12, 0, 0));

        setLeft(navigation);

        HBox.setHgrow(tabs, Priority.ALWAYS);

        VBox navigator = new VBox(
                8, explorer, inspector);

        navigator.getStyleClass().add(
                "navigator-panel");

        navigator.setPrefWidth(240);
        navigator.setMinWidth(190);
        navigator.setMaxWidth(270);

        VBox.setVgrow(explorer, Priority.ALWAYS);
        VBox.setVgrow(inspector, Priority.ALWAYS);

        navigator.visibleProperty().bind(
                tabs.getSelectionModel()
                        .selectedIndexProperty()
                        .isEqualTo(0));

        navigator.managedProperty().bind(
                navigator.visibleProperty());

        HBox workspace = new HBox(
                10, tabs, navigator);

        VBox.setVgrow(workspace, Priority.ALWAYS);

        overview.getChildren().add(workspace);

        return overview;
    }

    private void showPackageGraph() {

        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle("Package Dependency Graph");

        if (getScene() != null
                && getScene().getWindow() != null) {

            dialog.initOwner(getScene().getWindow());
        }

        DialogPane pane = dialog.getDialogPane();

        pane.setId("packageGraphDialog");

        pane.getButtonTypes().add(ButtonType.CLOSE);

        pane.setContent(
                new PackageDependencyGraphView(
                        result.getProject(),
                        result.getQuality()));

        pane.setPrefSize(1000, 700);

        dialog.setResizable(true);

        dialog.show();
    }

    private VBox createCard(
            String name,
            long value,
            String description,
            String accent,
            String symbol) {

        Label label = new Label(name);

        label.getStyleClass().add("metric-label");

        Label number =
                new Label(String.valueOf(value));

        if ("Diagnostics".equals(name)) {

            number.setId("dashboardDiagnosticsCount");
        }

        number.getStyleClass().add("metric-value");

        Label details = new Label(description);

        details.getStyleClass().add(
                "metric-description");

        details.setWrapText(true);

        details.setTextAlignment(
                TextAlignment.CENTER);

        Label icon = new Label(symbol);

        icon.getStyleClass().addAll(
                "metric-icon", accent);

        VBox values = new VBox(
                2, label, number);

        values.setAlignment(Pos.CENTER);
        values.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(values, Priority.ALWAYS);

        Region balance = new Region();

        balance.minWidthProperty().bind(
                icon.widthProperty());

        balance.prefWidthProperty().bind(
                icon.widthProperty());

        balance.maxWidthProperty().bind(
                icon.widthProperty());

        HBox heading = new HBox(
                8, icon, values, balance);

        heading.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(
                5, heading, details);

        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("metric-card");

        card.setPrefWidth(170);
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(card, Priority.ALWAYS);

        return card;
    }
}