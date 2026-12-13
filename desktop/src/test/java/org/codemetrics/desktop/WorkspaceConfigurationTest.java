package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.stage.Stage;

import org.codemetrics.application.configuration.QualityCheckSelection;
import org.codemetrics.model.FindingSeverity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class WorkspaceConfigurationTest {

    @TempDir
    Path projectDir;

    private WorkspaceView workspace;

    private final AtomicReference<Path> receivedPath =
            new AtomicReference<>();

    private final AtomicReference<QualityCheckSelection>
            receivedConfiguration = new AtomicReference<>();

    private final CountDownLatch analysisCalled =
            new CountDownLatch(1);

    @Start
    void start(Stage stage) {

        workspace = new WorkspaceView(
                SampleAnalysis.create(),

                (path, configuration) -> {

                    receivedPath.set(path);

                    receivedConfiguration.set(configuration);

                    analysisCalled.countDown();

                    return SampleAnalysis.create();
                },

                null);

        stage.setScene(new Scene(workspace, 1200, 800));

        stage.show();
    }

    @Test
    void forwardsSelectedConfiguration(FxRobot robot)
            throws InterruptedException {

        QualityCheckSelection configuration =
                new QualityCheckSelection(
                        Map.of("LONG_METHOD", 50.0),
                        Map.of("LONG_METHOD",
                                FindingSeverity.ERROR));

        robot.interact(() ->
                workspace.analyzeProject(
                        projectDir, configuration));

        assertTrue(
                analysisCalled.await(5, TimeUnit.SECONDS));

        assertEquals(
                projectDir,
                receivedPath.get());

        assertSame(
                configuration,
                receivedConfiguration.get());

        assertEquals(
                50.0,
                receivedConfiguration.get()
                        .getThresholds()
                        .get("LONG_METHOD"));

        assertEquals(
                FindingSeverity.ERROR,
                receivedConfiguration.get()
                        .getSeverities()
                        .get("LONG_METHOD"));
    }
}