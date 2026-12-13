
package org.codemetrics.desktop;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurve;

import org.codemetrics.model.*;

import java.util.*;

public final class PackageDependencyGraphView extends VBox {

    private static final double NODE_WIDTH = 190;
    private static final double NODE_HEIGHT = 64;

    private static final Color NORMAL =
            Color.web("#B5DFD0");

    private static final Color CYCLE =
            Color.web("#F3BA8A");

    private record Edge(String source, String target) {}

    public PackageDependencyGraphView(
            ProjectModel project,
            QualityReport quality) {

        setSpacing(12);
        setPadding(new Insets(12));

        Label title = new Label("Package dependency graph");
        title.getStyleClass().add("panel-title");

        Label legend = new Label(
                "Arrows: dependencies | Orange: cycle detected");

        legend.setWrapText(true);

        CheckBox showExternal =
                new CheckBox("Show external packages");

        showExternal.setId("showExternalPackages");
        showExternal.setSelected(false);

        VBox graphContent = new VBox();

        VBox.setVgrow(graphContent,
                javafx.scene.layout.Priority.ALWAYS);

        getChildren().addAll(
                title, legend, showExternal, graphContent);

        showExternal.selectedProperty().addListener(
                (observable, oldValue, newValue) ->
                        renderGraph(project, quality,
                                newValue, graphContent));

        renderGraph(project, quality, false, graphContent);
    }

    private void renderGraph(
            ProjectModel project,
            QualityReport quality,
            boolean showExternal,
            VBox graphContent) {

        graphContent.getChildren().clear();


        Set<String> packages = new TreeSet<>();

        for (ClassInfo info : project.getClasses()) {
            packages.add(info.getPackageName());
        }

        Set<String> internalPackages =
                Set.copyOf(packages);

        Set<Edge> edges = new LinkedHashSet<>();

        for (DependencyEdge dependency :
                project.getDependencies()) {

            String source = dependency.getSourcePackage();
            String target = dependency.getTargetPackage();

            if (!showExternal
                    && (!internalPackages.contains(source)
                    || !internalPackages.contains(target))) {
                continue;
            }

            packages.add(source);
            packages.add(target);

            edges.add(new Edge(source, target));
        }

        if (packages.isEmpty()) {

            Label empty = new Label("No packages available");

            empty.setId("emptyPackageGraph");

            graphContent.getChildren().add(empty);
            return;
        }

        Map<String, Integer> cycleGroups = new HashMap<>();

        List<List<String>> cycles =
                quality.getPackageCycles();

        for (int i = 0; i < cycles.size(); i++) {

            for (String pkg : cycles.get(i)) {
                cycleGroups.put(pkg, i);
            }
        }

        Pane graph = new Pane();

        graph.setStyle(
                "-fx-background-color: #13262B;");

        double radius = Math.max(
                180, packages.size() * 240.0 / (2 * Math.PI));

        double size = 2 * radius + 260;

        graph.setMinSize(size, size);
        graph.setPrefSize(size, size);

        double center = size / 2;

        Map<String, Point2D> positions =
                new LinkedHashMap<>();

        int index = 0;

        for (String pkg : packages) {

            double angle = -Math.PI / 2
                    + 2 * Math.PI * index++ / packages.size();

            positions.put(pkg, new Point2D(
                    center + radius * Math.cos(angle),
                    center + radius * Math.sin(angle)));
        }

        for (Edge edge : edges) {

            Integer group = cycleGroups.get(edge.source());

            boolean cyclic = group != null
                    && group.equals(
                            cycleGroups.get(edge.target()));

            boolean reciprocal = edges.contains(
                    new Edge(edge.target(), edge.source()));

            graph.getChildren().add(
                    createArrow(
                            edge,
                            positions.get(edge.source()),
                            positions.get(edge.target()),
                            cyclic,
                            reciprocal));
        }

        for (String pkg : packages) {

            Point2D position = positions.get(pkg);

            boolean cyclic = cycleGroups.containsKey(pkg);

            StackPane node = createPackage(pkg, cyclic);

            node.relocate(
                    position.getX() - NODE_WIDTH / 2,
                    position.getY() - NODE_HEIGHT / 2);

            graph.getChildren().add(node);
        }

        ScrollPane scroll = new ScrollPane(graph);

        scroll.setPannable(true);
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);

        VBox.setVgrow(scroll,
                javafx.scene.layout.Priority.ALWAYS);

        javafx.scene.Node original = scroll.getContent();

        javafx.scene.Group scaledGraph =
                new javafx.scene.Group(original);

        javafx.scene.transform.Scale zoom =
                new javafx.scene.transform.Scale(
                        1, 1, 0, 0);

        scaledGraph.getTransforms().add(zoom);

        javafx.scene.Group graphGroup =
                new javafx.scene.Group(scaledGraph);

        javafx.scene.layout.StackPane centeredGraph =
                new javafx.scene.layout.StackPane(graphGroup);

        centeredGraph.setAlignment(
                javafx.geometry.Pos.CENTER);

        centeredGraph.minWidthProperty().bind(
                javafx.beans.binding.Bindings.createDoubleBinding(
                        () -> scroll.getViewportBounds().getWidth(),
                        scroll.viewportBoundsProperty()));

        centeredGraph.minHeightProperty().bind(
                javafx.beans.binding.Bindings.createDoubleBinding(
                        () -> scroll.getViewportBounds().getHeight(),
                        scroll.viewportBoundsProperty()));

        scroll.setContent(centeredGraph);

        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);

        java.util.function.DoubleConsumer applyZoom =
                factor -> {

                    

                    double scale = Math.max(
                            0.03,
                            Math.min(4.0,
                                    zoom.getX() * factor));

                    zoom.setX(scale);
                    zoom.setY(scale);
                };

        scroll.addEventFilter(
                javafx.scene.input.ZoomEvent.ZOOM,
                event -> {

                    applyZoom.accept(
                            event.getZoomFactor());

                    event.consume();
                });

        scroll.addEventFilter(
                javafx.scene.input.ScrollEvent.SCROLL,
                event -> {

                    if (event.isControlDown()) {

                        applyZoom.accept(
                                Math.exp(
                                        event.getDeltaY()
                                                * 0.002));

                        event.consume();
                    }
                });

        scroll.setMinHeight(0);

        VBox.setVgrow(scroll,
                javafx.scene.layout.Priority.ALWAYS);

        graphContent.getChildren().add(scroll);
    }

    private StackPane createPackage(
            String name, boolean cyclic) {

        Label label = new Label(displayName(name));

        label.setWrapText(true);
        label.setAlignment(Pos.CENTER);
        label.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        label.setMaxWidth(NODE_WIDTH - 20);

        StackPane node = new StackPane(label);

        node.setMinSize(NODE_WIDTH, NODE_HEIGHT);
        node.setPrefSize(NODE_WIDTH, NODE_HEIGHT);
        node.setMaxSize(NODE_WIDTH, NODE_HEIGHT);

        node.getStyleClass().add("package-node");

        node.setAccessibleText(displayName(name));

        if (cyclic) {
            node.getStyleClass().add("cycle-package");
        }

        node.setStyle(cyclic
                ? "-fx-background-color: #74461D;"
                    + "-fx-border-color: #F3BA8A;"
                    + "-fx-background-radius: 8;"
                    + "-fx-border-radius: 8;"
                : "-fx-background-color: #24443E;"
                    + "-fx-border-color: #B5DFD0;"
                    + "-fx-background-radius: 8;"
                    + "-fx-border-radius: 8;");

        return node;
    }

    private Group createArrow(
            Edge edge,
            Point2D source,
            Point2D target,
            boolean cyclic,
            boolean reciprocal) {

        Color color = cyclic ? CYCLE : NORMAL;

        Group arrow = new Group();

        arrow.getStyleClass().add("package-edge");

        arrow.setAccessibleText(
                displayName(edge.source())
                        + " -> "
                        + displayName(edge.target()));

        if (cyclic) {
            arrow.getStyleClass().add("cycle-edge");
        }

        Point2D end;
        Point2D direction;

        if (source.equals(target)) {

            Point2D start = source.add(-45, -NODE_HEIGHT / 2);

            end = source.add(45, -NODE_HEIGHT / 2);

            Point2D control = source.add(0, -140);

            QuadCurve curve = new QuadCurve(
                    start.getX(), start.getY(),
                    control.getX(), control.getY(),
                    end.getX(), end.getY());

            curve.setFill(Color.TRANSPARENT);
            curve.setStroke(color);
            curve.setStrokeWidth(2);

            arrow.getChildren().add(curve);

            direction = end.subtract(control).normalize();

        } else if (reciprocal) {

            Point2D delta = target.subtract(source).normalize();

            Point2D normal = new Point2D(
                    -delta.getY(), delta.getX());

            Point2D control = source.midpoint(target)
                    .add(normal.multiply(60));

            Point2D start = boundary(source, control);

            end = boundary(target, control);

            QuadCurve curve = new QuadCurve(
                    start.getX(), start.getY(),
                    control.getX(), control.getY(),
                    end.getX(), end.getY());

            curve.setFill(Color.TRANSPARENT);
            curve.setStroke(color);
            curve.setStrokeWidth(2);

            arrow.getChildren().add(curve);

            direction = end.subtract(control).normalize();

        } else {

            Point2D start = boundary(source, target);

            end = boundary(target, source);

            Line line = new Line(
                    start.getX(), start.getY(),
                    end.getX(), end.getY());

            line.setStroke(color);
            line.setStrokeWidth(2);

            arrow.getChildren().add(line);

            direction = end.subtract(start).normalize();
        }

        Point2D base = end.subtract(
                direction.multiply(12));

        Point2D normal = new Point2D(
                -direction.getY(), direction.getX());

        Point2D left = base.add(normal.multiply(5));
        Point2D right = base.subtract(normal.multiply(5));

        Polygon head = new Polygon(
                end.getX(), end.getY(),
                left.getX(), left.getY(),
                right.getX(), right.getY());

        head.setFill(color);

        arrow.getChildren().add(head);

        return arrow;
    }

    private Point2D boundary(
            Point2D center, Point2D target) {

        Point2D delta = target.subtract(center);

        double horizontal = delta.getX() == 0
                ? Double.POSITIVE_INFINITY
                : NODE_WIDTH / (2 * Math.abs(delta.getX()));

        double vertical = delta.getY() == 0
                ? Double.POSITIVE_INFINITY
                : NODE_HEIGHT / (2 * Math.abs(delta.getY()));

        return center.add(delta.multiply(
                Math.min(horizontal, vertical)));
    }

    private String displayName(String name) {

        return name.isEmpty()
                ? "(default package)"
                : name;
    }
}
