package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ProjectConfigurationDialogTest
        extends ApplicationTest {

    @TempDir
    Path directory;

    private Stage stage;

    @Override
    public void start(Stage stage) {

        this.stage = stage;

        stage.setScene(
                new Scene(new StackPane(), 400, 300));

        stage.show();
    }

    @Test
    void acceptsRulesAndClasspath() throws Exception {

        Path rules = directory.resolve("rules.txt");

        Files.writeString(
                rules, "forbid ui -> database");

        interact(() -> {

            QualityConfigurationDialog dialog =
                    new QualityConfigurationDialog(
                            checks -> true);

            dialog.initOwner(stage);
            dialog.show();

            try {

                TextField rulesField = (TextField)
                        dialog.getDialogPane()
                                .lookup("#architectureRulesFile");

                TextArea classpath = (TextArea)
                        dialog.getDialogPane()
                                .lookup("#classpathEntries");

                rulesField.setText(rules.toString());
                classpath.setText(directory.toString());

                Button analyze = (Button)
                        dialog.getDialogPane()
                                .lookup("#confirmAnalysisButton");

                analyze.fire();

                ProjectAnalysisConfiguration config =
                        dialog.getProjectConfiguration()
                                .orElseThrow();

                assertEquals(1, config.rules().size());

                assertEquals(
                        List.of(directory),
                        config.classpathEntries());

                assertNotNull(dialog.getResult());

            } finally {
                dialog.close();
            }
        });
    }

    @Test
    void rejectsMissingRulesBeforeConfirmation() {

        AtomicBoolean confirmed = new AtomicBoolean();

        interact(() -> {

            QualityConfigurationDialog dialog =
                    new QualityConfigurationDialog(checks -> {
                        confirmed.set(true);
                        return true;
                    });

            dialog.initOwner(stage);
            dialog.show();

            try {

                TextField rules = (TextField)
                        dialog.getDialogPane()
                                .lookup("#architectureRulesFile");

                rules.setText(
                        directory.resolve("missing.txt")
                                .toString());

                Button analyze = (Button)
                        dialog.getDialogPane()
                                .lookup("#confirmAnalysisButton");

                analyze.fire();

                assertTrue(dialog.isShowing());
                assertFalse(confirmed.get());

                assertTrue(
                        dialog.getProjectConfiguration()
                                .isEmpty());

            } finally {
                dialog.close();
            }
        });
    }
}