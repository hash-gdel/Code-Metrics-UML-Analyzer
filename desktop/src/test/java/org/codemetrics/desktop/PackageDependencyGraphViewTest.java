
package org.codemetrics.desktop;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PackageDependencyGraphViewTest
        extends ApplicationTest {

    private Stage stage;

    private final SourceLocation location =
            new SourceLocation(
                    Path.of("Example.java"),
                    1, 1, 10, 1);

    @Override
    public void start(Stage stage) {

        this.stage = stage;

        stage.setScene(
                new Scene(new StackPane(), 900, 600));

        stage.show();
    }

    private ClassInfo type(String pkg) {

        return new ClassInfo(
                pkg + ".Example",
                pkg,
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                location);
    }

    private DependencyEdge edge(
            String source, String target) {

        return new DependencyEdge(
                source, target, "dependency", location);
    }

    private PackageDependencyGraphView show(
            List<ClassInfo> classes,
            List<DependencyEdge> edges,
            List<List<String>> cycles) {

        ProjectModel project = new ProjectModel(
                Path.of("sample"),
                List.of(),
                classes,
                List.of(),
                List.of(),
                edges,
                List.of());

        QualityReport quality = new QualityReport(
                List.of(),
                cycles,
                List.of());

        PackageDependencyGraphView view =
                new PackageDependencyGraphView(
                        project, quality);

        stage.getScene().setRoot(view);

        view.applyCss();
        view.layout();

        return view;
    }

    @Test
    void displaysPackagesAndDirectedDependencies() {

        interact(() -> {

            var view = show(
                    List.of(type("ui"), type("service")),
                    List.of(edge("ui", "service")),
                    List.of());

            assertEquals(2,
                    view.lookupAll(".package-node").size());

            assertEquals(1,
                    view.lookupAll(".package-edge").size());

            assertTrue(
                    view.lookupAll(".package-edge")
                            .stream()
                            .anyMatch(node ->
                                    "ui -> service".equals(
                                            node.getAccessibleText())));
        });
    }

    @Test
    void highlightsCyclePackages() {

        interact(() -> {

            var view = show(
                    List.of(
                            type("ui"),
                            type("service"),
                            type("database")),
                    List.of(
                            edge("ui", "service"),
                            edge("service", "database"),
                            edge("database", "service")),
                    List.of(
                            List.of("service", "database")));

            assertEquals(2,
                    view.lookupAll(".cycle-package").size());

            assertEquals(2,
                    view.lookupAll(".cycle-edge").size());
        });
    }

    @Test
    void preservesDisconnectedPackages() {

        interact(() -> {

            var view = show(
                    List.of(type("ui"), type("utils")),
                    List.of(),
                    List.of());

            assertEquals(2,
                    view.lookupAll(".package-node").size());

            assertTrue(
                    view.lookupAll(".package-edge").isEmpty());
        });
    }

    @Test
    void avoidsDuplicateEdges() {

        interact(() -> {

            var view = show(
                    List.of(type("ui"), type("service")),
                    List.of(
                            edge("ui", "service"),
                            edge("ui", "service")),
                    List.of());

            assertEquals(1,
                    view.lookupAll(".package-edge").size());
        });
    }

    @Test
    void handlesEmptyProject() {

        interact(() -> {

            var view = show(
                    List.of(), List.of(), List.of());

            assertNotNull(
                    view.lookup("#emptyPackageGraph"));

            assertTrue(
                    view.lookupAll(".package-node").isEmpty());
        });
    }
}
