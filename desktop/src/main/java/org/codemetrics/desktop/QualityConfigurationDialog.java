package org.codemetrics.desktop;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class QualityConfigurationDialog
        extends Dialog<QualityCheckSelection> {

    private final TextField longMethodThreshold =
            new TextField();

    private final TextField longParameterThreshold =
            new TextField();

    private final ComboBox<FindingSeverity> longMethodSeverity =
            new ComboBox<>();

    private final ComboBox<FindingSeverity> longParameterSeverity =
            new ComboBox<>();

    private final TextField architectureRulesFile =
            new TextField();

    private final TextArea classpathEntries =
            new TextArea();

    private final Label error = new Label();

    private final Predicate<List<String>> confirmation;

    private QualityCheckSelection selection;

    private ProjectAnalysisConfiguration projectConfiguration;

    public QualityConfigurationDialog() {
        this(null);
    }

    public QualityConfigurationDialog(
            Predicate<List<String>> confirmation) {

        this.confirmation = confirmation != null
                ? confirmation
                : this::confirmSkippedChecks;

        setTitle("Analysis configuration");

        setHeaderText(
                "Configure project analysis");

        setResizable(true);

        ButtonType analyzeType = new ButtonType(
                "Analyze project",
                ButtonBar.ButtonData.OK_DONE);

        getDialogPane().getButtonTypes().addAll(
                analyzeType,
                ButtonType.CANCEL);

        getDialogPane().setContent(createContent());

        getDialogPane().setPrefWidth(580);

        Button analyzeButton = (Button)
                getDialogPane().lookupButton(analyzeType);

        analyzeButton.setId("confirmAnalysisButton");

        analyzeButton.addEventFilter(
                ActionEvent.ACTION,
                event -> {
                    if (!validateConfiguration()) {
                        event.consume();
                    }
                });

        setResultConverter(button -> {

            if (button == analyzeType) {
                return selection;
            }

            selection = null;
            projectConfiguration = null;

            return null;
        });
    }

    public Optional<ProjectAnalysisConfiguration>
            getProjectConfiguration() {

        return Optional.ofNullable(
                projectConfiguration);
    }

    private VBox createContent() {

        Label description = new Label(
                "Choose which quality checks to perform "
                        + "and configure their severity.");

        description.setWrapText(true);

        configureThreshold(
                longMethodThreshold,
                "longMethodThreshold",
                "e.g. 50");

        configureThreshold(
                longParameterThreshold,
                "longParameterThreshold",
                "e.g. 5");

        configureSeverity(
                longMethodSeverity,
                "longMethodSeverity");

        configureSeverity(
                longParameterSeverity,
                "longParameterSeverity");

        Label methodTitle = new Label("Long Method");

        Label parameterTitle =
                new Label("Long Parameter List");

        methodTitle.setStyle("-fx-font-weight: bold;");
        parameterTitle.setStyle("-fx-font-weight: bold;");

        GridPane form = new GridPane();

        form.setHgap(15);
        form.setVgap(10);

        form.add(new Label("Quality check"), 0, 0);
        form.add(new Label("Threshold"), 1, 0);
        form.add(new Label("Severity"), 2, 0);

        form.add(methodTitle, 0, 1);
        form.add(longMethodThreshold, 1, 1);
        form.add(longMethodSeverity, 2, 1);

        form.add(parameterTitle, 0, 2);
        form.add(longParameterThreshold, 1, 2);
        form.add(longParameterSeverity, 2, 2);

        Label rulesTitle =
                new Label("Architecture rules");

        rulesTitle.setStyle("-fx-font-weight: bold;");

        architectureRulesFile.setId(
                "architectureRulesFile");

        architectureRulesFile.setPromptText(
                "Optional path to architecture rules file");

        Label rulesHelp = new Label(
                "Rule format: forbid ui -> database");

        rulesHelp.setWrapText(true);

        Label classpathTitle =
                new Label("External classpath");

        classpathTitle.setStyle(
                "-fx-font-weight: bold;");

        classpathEntries.setId("classpathEntries");

        classpathEntries.setPromptText(
                "Enter one JAR or directory path per line");

        classpathEntries.setPrefRowCount(3);

        Label information = new Label(
                "Leave optional thresholds empty if you "
                        + "do not want to perform those checks. "
                        + "Confirmation will be required.");

        information.setWrapText(true);

        information.setStyle(
                "-fx-text-fill: #895322;"
                        + "-fx-padding: 10px;");

        error.setId("configurationError");
        error.setWrapText(true);

        error.setStyle(
                "-fx-text-fill: #B42318;"
                        + "-fx-font-weight: bold;");

        VBox content = new VBox(
                15,
                description,
                new Separator(),
                form,
                new Separator(),
                new VBox(
                        6,
                        rulesTitle,
                        architectureRulesFile,
                        rulesHelp),
                new VBox(
                        6,
                        classpathTitle,
                        classpathEntries),
                new Separator(),
                information,
                error);

        content.setPadding(new Insets(15));

        return content;
    }

    private void configureThreshold(
            TextField field,
            String id,
            String placeholder) {

        field.setId(id);
        field.setPromptText(placeholder);
        field.setPrefWidth(130);
    }

    private void configureSeverity(
            ComboBox<FindingSeverity> comboBox,
            String id) {

        comboBox.setId(id);

        comboBox.getItems().setAll(
                FindingSeverity.values());

        comboBox.setValue(
                FindingSeverity.WARNING);

        comboBox.setPrefWidth(130);
    }

    private boolean validateConfiguration() {

        error.setText("");
        selection = null;
        projectConfiguration = null;

        try {

            Map<String, Double> thresholds =
                    new HashMap<>();

            addThreshold(
                    thresholds,
                    "LONG_METHOD",
                    longMethodThreshold);

            addThreshold(
                    thresholds,
                    "LONG_PARAMETER_LIST",
                    longParameterThreshold);

            Map<String, FindingSeverity> severities =
                    new HashMap<>();

            severities.put(
                    "LONG_METHOD",
                    longMethodSeverity.getValue());

            severities.put(
                    "LONG_PARAMETER_LIST",
                    longParameterSeverity.getValue());

            QualityCheckSelection candidate =
                    new QualityCheckSelection(
                            thresholds,
                            severities);

            ProjectAnalysisConfiguration projectCandidate =
                    ProjectAnalysisConfiguration.parse(
                            candidate,
                            architectureRulesFile.getText(),
                            classpathEntries.getText());

            List<String> missingChecks =
                    candidate.getMissingOptionalChecks();

            if (!missingChecks.isEmpty()
                    && !confirmation.test(missingChecks)) {

                return false;
            }

            selection = candidate;

            projectConfiguration = projectCandidate;

            return true;

        } catch (IllegalArgumentException e) {

            error.setText(e.getMessage());

            return false;
        }
    }

    private void addThreshold(
            Map<String, Double> thresholds,
            String check,
            TextField field) {

        String value = field.getText().trim();

        if (value.isEmpty()) {
            return;
        }

        try {

            thresholds.put(
                    check,
                    Double.parseDouble(value));

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Invalid numerical threshold for "
                            + check);
        }
    }

    private boolean confirmSkippedChecks(
            List<String> checks) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION);

        alert.initOwner(
                getDialogPane().getScene().getWindow());

        alert.setTitle("Missing quality thresholds");

        alert.setHeaderText(
                "Some quality checks will be skipped");

        StringBuilder message = new StringBuilder(
                "The following checks have no configured "
                        + "threshold:\n\n");

        for (String check : checks) {

            message.append("- ")
                    .append(check)
                    .append("\n");
        }

        message.append(
                "\nThese checks will not be evaluated "
                        + "and will be listed in the report."
                        + "\n\nDo you want to continue?");

        alert.setContentText(message.toString());

        ButtonType continueButton = new ButtonType(
                "Continue analysis",
                ButtonBar.ButtonData.OK_DONE);

        ButtonType configureButton = new ButtonType(
                "Configure thresholds",
                ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(
                configureButton,
                continueButton);

        return alert.showAndWait()
                .filter(continueButton::equals)
                .isPresent();
    }
}