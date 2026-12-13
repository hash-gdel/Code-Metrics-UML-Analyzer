package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GodClassDialogTest extends ApplicationTest {

    private Stage stage;

    @Override
    public void start(Stage stage) {

        this.stage = stage;

        stage.setScene(
                new Scene(new StackPane(), 400, 300));

        stage.show();
    }

    @Test
    void acceptsCompleteGodClassConfiguration() {

        interact(() -> {

            QualityConfigurationDialog dialog =
                    openDialog(checks -> true);

            try {

                field(dialog, "godClassLocThreshold")
                        .setText("100");

                field(dialog, "godClassCcThreshold")
                        .setText("20");

                field(dialog, "godClassCboThreshold")
                        .setText("5");

                severity(dialog)
                        .setValue(FindingSeverity.ERROR);

                analyze(dialog);

                QualityCheckSelection result =
                        dialog.getResult();

                assertNotNull(result);

                assertEquals(
                        100.0,
                        result.getThresholds()
                                .get("GOD_CLASS_LOC"));

                assertEquals(
                        20.0,
                        result.getThresholds()
                                .get("GOD_CLASS_CC"));

                assertEquals(
                        5.0,
                        result.getThresholds()
                                .get("GOD_CLASS_CBO"));

                assertEquals(
                        FindingSeverity.ERROR,
                        result.getSeverities()
                                .get("GOD_CLASS"));

                assertFalse(
                        result.getMissingOptionalChecks()
                                .contains("GOD_CLASS"));

            } finally {
                dialog.close();
            }
        });
    }

    @Test
    void confirmsPartiallyConfiguredOptionalGodClass() {

        AtomicReference<List<String>> skipped =
                new AtomicReference<>();

        interact(() -> {

            QualityConfigurationDialog dialog =
                    openDialog(checks -> {
                        skipped.set(checks);
                        return true;
                    });

            try {

                field(dialog, "godClassLocThreshold")
                        .setText("100");

                analyze(dialog);

                assertNotNull(dialog.getResult());

                assertNotNull(skipped.get());

                assertTrue(
                        skipped.get().contains("GOD_CLASS"));

            } finally {
                dialog.close();
            }
        });
    }

    @Test
    void rejectsIncompleteMandatoryGodClass() {

        interact(() -> {

            QualityConfigurationDialog dialog =
                    openDialog(checks ->
                            fail("Invalid configuration must not be confirmed"));

            try {

                field(dialog, "godClassLocThreshold")
                        .setText("100");

                severity(dialog)
                        .setValue(FindingSeverity.ERROR);

                analyze(dialog);

                assertTrue(dialog.isShowing());

                assertNull(dialog.getResult());

                Label error = (Label)
                        dialog.getDialogPane()
                                .lookup("#configurationError");

                assertTrue(
                        error.getText().contains("GOD_CLASS"));

            } finally {
                dialog.close();
            }
        });
    }

    private QualityConfigurationDialog openDialog(
            java.util.function.Predicate<List<String>>
                    confirmation) {

        QualityConfigurationDialog dialog =
                new QualityConfigurationDialog(
                        confirmation);

        dialog.initOwner(stage);
        dialog.show();

        return dialog;
    }

    private TextField field(
            QualityConfigurationDialog dialog,
            String id) {

        TextField field = (TextField)
                dialog.getDialogPane().lookup("#" + id);

        assertNotNull(field, "Missing field: " + id);

        return field;
    }

    @SuppressWarnings("unchecked")
    private ComboBox<FindingSeverity> severity(
            QualityConfigurationDialog dialog) {

        ComboBox<FindingSeverity> combo =
                (ComboBox<FindingSeverity>)
                        dialog.getDialogPane()
                                .lookup("#godClassSeverity");

        assertNotNull(combo);

        return combo;
    }

    private void analyze(
            QualityConfigurationDialog dialog) {

        Button button = (Button)
                dialog.getDialogPane()
                        .lookup("#confirmAnalysisButton");

        button.fire();
    }
}