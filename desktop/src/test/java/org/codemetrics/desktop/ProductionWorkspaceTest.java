package org.codemetrics.desktop;

import javafx.scene.control.Button;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ProductionWorkspaceTest extends ApplicationTest {

    @TempDir
    Path projectDir;

    private WorkspaceView workspace;

    @Override
    public void start(Stage stage) {

        new Main().start(stage);

        workspace = (WorkspaceView)
                stage.getScene().getRoot();
    }

    @Test
    void analyzesRealProjectAndExportsItsUml()
            throws Exception {

        Files.writeString(
                projectDir.resolve("Customer.java"),
                """
                public class Customer {
                    private String name;

                    public String getName() {
                        return name;
                    }
                }
                """);

        QualityCheckSelection configuration =
                new QualityCheckSelection(
                        Map.of(
                                "LONG_METHOD", 50.0,
                                "LONG_PARAMETER_LIST", 5.0
                        ),
                        Map.of()
                );

        CountDownLatch completed = new CountDownLatch(1);

        interact(() -> {

            Button open = lookup("#openProjectFolder")
                    .queryButton();

            open.disabledProperty().addListener(
                    (observable, previous, current) -> {
                        if (!current) {
                            completed.countDown();
                        }
                    });

            workspace.analyzeProject(
                    projectDir, configuration);
        });

        assertTrue(completed.await(
                15, TimeUnit.SECONDS));

        Path destination =
                projectDir.resolve("diagram.puml");

        interact(() -> assertDoesNotThrow(
                () -> workspace.exportUml(destination)));

        assertTrue(Files.exists(destination));

        String diagram = Files.readString(destination);

        assertTrue(diagram.contains("Customer"));
        assertTrue(diagram.contains("getName"));
        assertFalse(diagram.contains("StudentService"));
    }
}