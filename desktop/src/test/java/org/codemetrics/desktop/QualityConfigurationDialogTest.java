
package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class QualityConfigurationDialogTest {

    private QualityConfigurationDialog dialog;

    private final List<String> requestedConfirmation =
            new ArrayList<>();

    private boolean acceptSkipped = true;

    @Start
    void start(Stage stage) {

        stage.setScene(new Scene(new StackPane(), 800, 600));
        stage.show();

        dialog = new QualityConfigurationDialog(checks -> {
            requestedConfirmation.addAll(checks);
            return acceptSkipped;
        });

        dialog.initOwner(stage);
        dialog.show();
    }

    @Test
    void acceptsCompleteConfiguration(FxRobot robot) {

        robot.interact(() -> {

            threshold("longMethodThreshold").setText("50");
            threshold("longParameterThreshold").setText("5");

            threshold("godClassLocThreshold").setText("100");
            threshold("godClassCcThreshold").setText("20");
            threshold("godClassCboThreshold").setText("5");

            threshold("featureEnvyThreshold").setText("3");
            threshold("maxClassCcThreshold").setText("30");

            unusedMembers().setSelected(true);

            submit();
        });

        QualityCheckSelection result = dialog.getResult();

        assertNotNull(result);

        assertEquals(
                Map.of(
                        "LONG_METHOD", 50.0,
                        "LONG_PARAMETER_LIST", 5.0,
                        "GOD_CLASS_LOC", 100.0,
                        "GOD_CLASS_CC", 20.0,
                        "GOD_CLASS_CBO", 5.0,
                        "FEATURE_ENVY", 3.0,
                        "MAX_CLASS_CC", 30.0),
                result.getThresholds());

        assertEquals(FindingSeverity.WARNING,
                result.getSeverities()
                        .get("UNUSED_PRIVATE_MEMBERS"));

        assertTrue(requestedConfirmation.isEmpty());
    }

    @Test
    void requestsConfirmationForMissingThreshold(
            FxRobot robot) {

        robot.interact(() -> {

            threshold("longMethodThreshold").setText("50");

            submit();
        });

        assertEquals(
                List.of(
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS",
                        "MAX_CLASS_CC"),
                requestedConfirmation);

        assertNotNull(dialog.getResult());
    }

    @Test
    void respectsRejectedConfirmation(FxRobot robot) {

        acceptSkipped = false;

        robot.interact(this::submit);

        assertNull(dialog.getResult());
        assertTrue(dialog.isShowing());

        assertEquals(
                List.of(
                        "LONG_METHOD",
                        "LONG_PARAMETER_LIST",
                        "GOD_CLASS",
                        "FEATURE_ENVY",
                        "UNUSED_PRIVATE_MEMBERS",
                        "MAX_CLASS_CC"),
                requestedConfirmation);
    }

    @Test
    void rejectsInvalidThreshold(FxRobot robot) {

        robot.interact(() -> {

            threshold("longMethodThreshold").setText("-5");

            submit();
        });

        assertNull(dialog.getResult());
        assertTrue(dialog.isShowing());
        assertFalse(errorMessage().isBlank());
        assertTrue(requestedConfirmation.isEmpty());
    }

    @Test
    void rejectsMissingMandatoryThreshold(FxRobot robot) {

        robot.interact(() -> {

            severity("longMethodSeverity")
                    .setValue(FindingSeverity.ERROR);

            submit();
        });

        assertNull(dialog.getResult());
        assertTrue(dialog.isShowing());
        assertFalse(errorMessage().isBlank());
        assertTrue(requestedConfirmation.isEmpty());
    }

    @Test
    void preservesSelectedSeverity(FxRobot robot) {

        robot.interact(() -> {

            threshold("longMethodThreshold").setText("50");
            threshold("longParameterThreshold").setText("5");

            severity("longMethodSeverity")
                    .setValue(FindingSeverity.ERROR);

            submit();
        });

        assertNotNull(dialog.getResult());

        assertEquals(
                FindingSeverity.ERROR,
                dialog.getResult()
                        .getSeverities()
                        .get("LONG_METHOD"));
    }

    @Test
    void leavesUnusedPrivateMembersDisabledByDefault(
            FxRobot robot) {

        robot.interact(() -> {

            assertFalse(unusedMembers().isSelected());

            assertTrue(
                    severity("unusedPrivateMembersSeverity")
                            .isDisabled());

            submit();
        });

        assertNotNull(dialog.getResult());

        assertFalse(dialog.getResult()
                .getSeverities()
                .containsKey("UNUSED_PRIVATE_MEMBERS"));

        assertTrue(requestedConfirmation
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void enablesUnusedPrivateMembersExplicitly(
            FxRobot robot) {

        robot.interact(() -> {

            unusedMembers().setSelected(true);

            assertFalse(
                    severity("unusedPrivateMembersSeverity")
                            .isDisabled());

            severity("unusedPrivateMembersSeverity")
                    .setValue(FindingSeverity.ERROR);

            submit();
        });

        assertNotNull(dialog.getResult());

        assertEquals(
                FindingSeverity.ERROR,
                dialog.getResult().getSeverities()
                        .get("UNUSED_PRIVATE_MEMBERS"));

        assertFalse(requestedConfirmation
                .contains("UNUSED_PRIVATE_MEMBERS"));
    }

    @Test
    void rejectsMissingMandatoryComplexityThreshold(
            FxRobot robot) {

        robot.interact(() -> {

            severity("maxClassCcSeverity")
                    .setValue(FindingSeverity.ERROR);

            submit();
        });

        assertNull(dialog.getResult());
        assertTrue(dialog.isShowing());
        assertFalse(errorMessage().isBlank());
        assertTrue(requestedConfirmation.isEmpty());
    }

    @Test
    void cancellationProducesNoConfiguration(FxRobot robot) {

        robot.interact(() -> {

            Button cancel = (Button) dialog.getDialogPane()
                    .lookupButton(ButtonType.CANCEL);

            cancel.fire();
        });

        assertNull(dialog.getResult());
        assertFalse(dialog.isShowing());
    }

    private CheckBox unusedMembers() {

        CheckBox checkbox = (CheckBox) dialog.getDialogPane()
                .lookup("#unusedPrivateMembersEnabled");

        assertNotNull(checkbox);

        return checkbox;
    }

    private TextField threshold(String id) {

        return (TextField) dialog.getDialogPane()
                .lookup("#" + id);
    }

    @SuppressWarnings("unchecked")
    private ComboBox<FindingSeverity> severity(String id) {

        return (ComboBox<FindingSeverity>)
                dialog.getDialogPane().lookup("#" + id);
    }

    private String errorMessage() {

        Label error = (Label) dialog.getDialogPane()
                .lookup("#configurationError");

        return error.getText();
    }

    private void submit() {

        Button analyze = (Button) dialog.getDialogPane()
                .lookup("#confirmAnalysisButton");

        analyze.fire();
    }
}
