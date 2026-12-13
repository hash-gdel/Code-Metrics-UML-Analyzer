
package org.codemetrics.desktop;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class QualityConfigurationDialog
        extends Dialog<QualityCheckSelection> {

    private final Map<String, TextField> thresholdFields =
            new LinkedHashMap<>();

    private final Map<String, ComboBox<FindingSeverity>>
            severityFields = new LinkedHashMap<>();

    private final Map<String, CheckBox> enabledFields =
            new LinkedHashMap<>();

    private final TextField architectureRulesFile = new TextField();
    private final TextArea classpathEntries = new TextArea();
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
        setHeaderText("Configure project analysis");
        setResizable(true);

        ButtonType analyzeType = new ButtonType(
                "Analyze project",
                ButtonBar.ButtonData.OK_DONE);

        getDialogPane().getButtonTypes().addAll(
                analyzeType, ButtonType.CANCEL);

        ScrollPane scroll = new ScrollPane(createContent());
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(520);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        getDialogPane().setContent(scroll);
        getDialogPane().setPrefWidth(650);

        Button analyzeButton = (Button)
                getDialogPane().lookupButton(analyzeType);

        analyzeButton.setId("confirmAnalysisButton");

        analyzeButton.addEventFilter(ActionEvent.ACTION, event -> {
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

        return Optional.ofNullable(projectConfiguration);
    }

    private VBox createContent() {

        Label description = new Label(
                "Choose which quality checks to perform "
                        + "and configure their severity.");

        description.setWrapText(true);

        GridPane form = createQualityForm();

        Label rulesTitle = new Label("Architecture rules");
        rulesTitle.setStyle("-fx-font-weight: bold;");

        architectureRulesFile.setId("architectureRulesFile");

        architectureRulesFile.setPromptText(
                "Optional path to architecture rules file");

        Label rulesHelp = new Label(
                "Rule format: forbid ui -> database");

        rulesHelp.setWrapText(true);

        Label classpathTitle = new Label("External classpath");
        classpathTitle.setStyle("-fx-font-weight: bold;");

        classpathEntries.setId("classpathEntries");

        classpathEntries.setPromptText(
                "Enter one JAR or directory path per line");

        classpathEntries.setPrefRowCount(3);

        Label information = new Label(
                "Leave optional thresholds empty to skip checks. "
                        + "Checks with multiple thresholds require "
                        + "all their values. "
                        + "Checks without thresholds must be "
                        + "explicitly enabled. "
                        + "Confirmation is required before "
                        + "skipping optional checks.");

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

    private GridPane createQualityForm() {

        GridPane form = new GridPane();

        form.setHgap(15);
        form.setVgap(10);

        form.add(new Label("Quality check"), 0, 0);
        form.add(new Label("Configuration"), 1, 0);
        form.add(new Label("Severity"), 2, 0);

        int row = 1;

        for (QualityCheckSelection.CheckDefinition check :
                QualityCheckSelection.supportedChecks()) {

            ComboBox<FindingSeverity> severity = new ComboBox<>();

            severity.setId(
                    controlIdPrefix(check.id()) + "Severity");

            severity.getItems().setAll(
                    FindingSeverity.values());

            severity.setValue(FindingSeverity.WARNING);
            severity.setPrefWidth(130);

            severityFields.put(check.id(), severity);

            if (check.thresholdKeys().isEmpty()) {

                Label title = new Label(
                        displayName(check.id()));

                title.setStyle("-fx-font-weight: bold;");

                CheckBox enabled = new CheckBox("Enable");

                enabled.setId(
                        controlIdPrefix(check.id()) + "Enabled");

                enabled.setSelected(false);

                severity.disableProperty().bind(
                        enabled.selectedProperty().not());

                enabledFields.put(check.id(), enabled);

                form.add(title, 0, row);
                form.add(enabled, 1, row);
                form.add(severity, 2, row);

                row++;

                continue;
            }

            int firstRow = row;

            for (String key : check.thresholdKeys()) {

                Label title = new Label(displayName(key));
                title.setStyle("-fx-font-weight: bold;");

                TextField threshold = new TextField();

                threshold.setId(
                        controlIdPrefix(key) + "Threshold");

                threshold.setPromptText(placeholder(key));
                threshold.setPrefWidth(130);

                thresholdFields.put(key, threshold);

                form.add(title, 0, row);
                form.add(threshold, 1, row);

                row++;
            }

            form.add(
                    severity,
                    2,
                    firstRow,
                    1,
                    row - firstRow);
        }

        return form;
    }

    private String displayName(String key) {

        return switch (key) {

            case "LONG_METHOD" -> "Long Method";

            case "LONG_PARAMETER_LIST" ->
                    "Long Parameter List";

            case "GOD_CLASS_LOC" -> "God Class - LOC";

            case "GOD_CLASS_CC" -> "God Class - CC";

            case "GOD_CLASS_CBO" -> "God Class - CBO";

            case "FEATURE_ENVY" -> "Feature Envy";

            case "UNUSED_PRIVATE_MEMBERS" ->
                    "Unused Private Members";

            case "MAX_CLASS_CC" ->
                    "Maximum Class Complexity";

            default -> key.replace('_', ' ');
        };
    }

    private String placeholder(String key) {

        return switch (key) {

            case "LONG_METHOD" -> "e.g. 50";

            case "LONG_PARAMETER_LIST" -> "e.g. 5";

            case "GOD_CLASS_LOC" -> "e.g. 100";

            case "GOD_CLASS_CC" -> "e.g. 20";

            case "GOD_CLASS_CBO" -> "e.g. 5";

            case "FEATURE_ENVY" -> "e.g. 3";

            case "MAX_CLASS_CC" -> "e.g. 30";

            default -> "Optional";
        };
    }

    private String controlIdPrefix(String key) {

        if ("LONG_PARAMETER_LIST".equals(key)) {
            return "longParameter";
        }

        String[] words = key.toLowerCase(Locale.ROOT)
                .split("_");

        StringBuilder result = new StringBuilder(words[0]);

        for (int i = 1; i < words.length; i++) {

            result.append(
                    Character.toUpperCase(
                            words[i].charAt(0)));

            result.append(words[i].substring(1));
        }

        return result.toString();
    }

    private boolean validateConfiguration() {

        error.setText("");

        selection = null;
        projectConfiguration = null;

        try {

            Map<String, Double> thresholds =
                    new LinkedHashMap<>();

            for (Map.Entry<String, TextField> entry :
                    thresholdFields.entrySet()) {

                addThreshold(
                        thresholds,
                        entry.getKey(),
                        entry.getValue());
            }

            Map<String, FindingSeverity> severities =
                    new LinkedHashMap<>();

            for (Map.Entry<String, ComboBox<FindingSeverity>>
                    entry : severityFields.entrySet()) {

                CheckBox enabled =
                        enabledFields.get(entry.getKey());

                if (enabled != null
                        && !enabled.isSelected()) {
                    continue;
                }

                severities.put(
                        entry.getKey(),
                        entry.getValue().getValue());
            }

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
                    "Invalid numerical threshold for " + check);
        }
    }

    private boolean confirmSkippedChecks(List<String> checks) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION);

        alert.initOwner(
                getDialogPane().getScene().getWindow());

        alert.setTitle("Missing quality configuration");

        alert.setHeaderText(
                "Some quality checks will be skipped");

        StringBuilder message = new StringBuilder(
                "The following checks are not configured "
                        + "or enabled:\n\n");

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
                "Configure checks",
                ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(
                configureButton,
                continueButton);

        return alert.showAndWait()
                .filter(continueButton::equals)
                .isPresent();
    }
}
