
package org.codemetrics.desktop;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.codemetrics.model.*;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class PackageGraphFilterTest extends ApplicationTest {

    private PackageDependencyGraphView view;
    private ProjectModel project;

    @Override
    public void start(Stage stage) {

        Path root = Path.of("sample");

        SourceLocation location = new SourceLocation(
                root.resolve("Example.java"),
                1, 1, 10, 1);

        ClassInfo ui = new ClassInfo(
                "ui.Example", "ui", TypeKind.CLASS,
                Set.of(), Optional.empty(),
                List.of(), List.of(), List.of(),
                location);

        ClassInfo service = new ClassInfo(
                "service.Example", "service", TypeKind.CLASS,
                Set.of(), Optional.empty(),
                List.of(), List.of(), List.of(),
                location);

        project = new ProjectModel(
                root,
                List.of(),
                List.of(ui, service),
                List.of(),
                List.of(),
                List.of(
                        new DependencyEdge(
                                "ui", "service",
                                "dependency", location),
                        new DependencyEdge(
                                "service", "ui",
                                "dependency", location),
                        new DependencyEdge(
                                "service", "java.io",
                                "dependency", location)),
                List.of());

        QualityReport quality = new QualityReport(
                List.of(),
                List.of(List.of("ui", "service")),
                List.of());

        view = new PackageDependencyGraphView(
                project, quality);

        stage.setScene(new Scene(view, 900, 600));
        stage.show();
    }

    @Test
    void displaysOnlyInternalPackagesByDefault() {

        interact(() -> {

            assertEquals(
                    Set.of("ui", "service"),
                    visiblePackages());

            assertEquals(2,
                    view.lookupAll(".package-edge").size());

            assertFalse(externalCheckbox().isSelected());
        });
    }

    @Test
    void allowsShowingExternalPackages() {

        interact(() -> {

            externalCheckbox().fire();
            view.applyCss();
            view.layout();

            assertEquals(
                    Set.of("ui", "service", "java.io"),
                    visiblePackages());

            assertEquals(3,
                    view.lookupAll(".package-edge").size());
        });
    }

    @Test
    void allowsHidingExternalPackagesAgain() {

        interact(() -> {

            externalCheckbox().fire();
            view.applyCss();
            view.layout();
            externalCheckbox().fire();
            view.applyCss();
            view.layout();

            assertEquals(
                    Set.of("ui", "service"),
                    visiblePackages());
        });
    }

    @Test
    void preservesCycleHighlighting() {

        interact(() -> {

            assertEquals(2,
                    view.lookupAll(".cycle-package").size());

            externalCheckbox().fire();
            view.applyCss();
            view.layout();

            assertEquals(2,
                    view.lookupAll(".cycle-package").size());

            assertEquals(2,
                    view.lookupAll(".cycle-edge").size());
        });
    }

    @Test
    void doesNotModifyAnalysisResults() {

        interact(() -> {

            externalCheckbox().fire();
            view.applyCss();
            view.layout();
            externalCheckbox().fire();
            view.applyCss();
            view.layout();

            assertEquals(3,
                    project.getDependencies().size());
        });
    }

    @Test
    void supportsTouchpadPinchZoom() {

        interact(() -> {

            javafx.scene.control.ScrollPane scroll =
                    (javafx.scene.control.ScrollPane)
                            view.lookup(".scroll-pane");

            assertNotNull(scroll);

            double before = ((javafx.scene.Parent) scroll.getContent()).getChildrenUnmodifiable().get(0)
                    .getLayoutBounds().getWidth();

            fireZoom(scroll, 0.8);

            view.applyCss();
            view.layout();

            double smaller = ((javafx.scene.Parent) scroll.getContent()).getChildrenUnmodifiable().get(0)
                    .getLayoutBounds().getWidth();

            assertTrue(smaller < before);

            fireZoom(scroll, 1.2);

            view.applyCss();
            view.layout();

            assertTrue(((javafx.scene.Parent) scroll.getContent()).getChildrenUnmodifiable().get(0)
                    .getLayoutBounds().getWidth() > smaller);
        });
    }

    private void fireZoom(
            javafx.scene.Node target, double factor) {

        target.fireEvent(
                new javafx.scene.input.ZoomEvent(
                        javafx.scene.input.ZoomEvent.ZOOM,
                        100, 100, 100, 100,
                        false, false, false, false,
                        false, false,
                        factor, factor, null));
    }

    @Test
    void centersGraphWhenZoomedOut() {

        interact(() -> {

            javafx.scene.control.ScrollPane scroll =
                    (javafx.scene.control.ScrollPane)
                            view.lookup(".scroll-pane");

            fireZoom(scroll, 0.3);

            view.applyCss();
            view.layout();

            javafx.scene.Parent content =
                    (javafx.scene.Parent) scroll.getContent();

            javafx.scene.Node graph =
                    content.getChildrenUnmodifiable().get(0);

            javafx.scene.Node viewport =
                    scroll.lookup(".viewport");

            assertNotNull(viewport);

            javafx.geometry.Bounds graphBounds =
                    graph.localToScene(graph.getBoundsInLocal());

            javafx.geometry.Bounds viewportBounds =
                    viewport.localToScene(
                            viewport.getBoundsInLocal());

            assertTrue(graphBounds.getWidth()
                    < viewportBounds.getWidth());

            assertTrue(graphBounds.getHeight()
                    < viewportBounds.getHeight());

            assertEquals(
                    viewportBounds.getCenterX(),
                    graphBounds.getCenterX(), 2.0);

            assertEquals(
                    viewportBounds.getCenterY(),
                    graphBounds.getCenterY(), 2.0);
        });
    }

    private CheckBox externalCheckbox() {

        return (CheckBox)
                view.lookup("#showExternalPackages");
    }

    private Set<String> visiblePackages() {

        return view.lookupAll(".package-node")
                .stream()
                .map(Node::getAccessibleText)
                .collect(Collectors.toSet());
    }
}
