package org.codemetrics.desktop;

import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.transform.Scale;
import org.codemetrics.model.*;
import java.util.*;
import java.util.function.Consumer;

public class UmlDiagramView extends VBox {
    private final FlowPane classContainer;
    private final Pane arrowLayer;
    private final Canvas background;
    private final StackPane canvas;
    private final ScrollPane scrollPane;
    private final Scale scale = new Scale(1, 1, 0, 0);
    private final Label zoomLabel = new Label("100%");
    private final List<TypeReference> references;
    private final Map<String, UmlClassView> classViews = new LinkedHashMap<>();
    private final Map<String, String> packages = new LinkedHashMap<>();
    private Consumer<String> onClassSelected = name -> {};
    private String inspectedClass;
    private boolean resizing;

    public UmlDiagramView(List<ClassInfo> classes) {
        this(classes, List.of());
    }

    public UmlDiagramView(ProjectModel project) {
        this(project.getClasses(), project.getTypeReferences());
    }

    private UmlDiagramView(List<ClassInfo> classes, List<TypeReference> references) {
        this.references = List.copyOf(references);
        classContainer = new FlowPane();
        classContainer.setId("umlClassContainer");
        classContainer.setHgap(44);
        classContainer.setVgap(58);
        classContainer.setPadding(new Insets(44, 24, 30, 24));
        classContainer.setAlignment(Pos.TOP_LEFT);
        classContainer.setRowValignment(VPos.TOP);
        background = new Canvas();
        background.setManaged(false);
        background.setMouseTransparent(true);
        arrowLayer = new Pane();
        arrowLayer.setId("umlArrowLayer");
        arrowLayer.setManaged(false);
        arrowLayer.setMouseTransparent(true);
        canvas = new StackPane(background, classContainer, arrowLayer) {
            @Override
            protected void layoutChildren() {
                super.layoutChildren();
                classContainer.layout();
                background.setWidth(getWidth());
                background.setHeight(getHeight());
                arrowLayer.resizeRelocate(classContainer.getLayoutX(), classContainer.getLayoutY(),
                        classContainer.getWidth(), classContainer.getHeight());
                drawBackground();
                updateArrows();
            }
        };
        canvas.getTransforms().add(scale);
        Group zoomContent = new Group(canvas);
        zoomContent.setAutoSizeChildren(false);
        scrollPane = new ScrollPane(zoomContent);
        scrollPane.setPannable(true);
        scrollPane.setFitToWidth(false);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        scrollPane.getStyleClass().add("uml-scroll");
        scrollPane.viewportBoundsProperty().addListener((observable, oldValue, newValue) -> resizeCanvas());
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        setMinHeight(160);
        setSpacing(0);
        getChildren().addAll(scrollPane, createControls());
        setClasses(classes);
    }

    private HBox createControls() {
        Button minus = zoomButton("-", "zoomOutButton", () -> setZoom(getZoom() - 0.2));
        Button plus = zoomButton("+", "zoomInButton", () -> setZoom(getZoom() + 0.2));
        Button reset = zoomButton("Reset", "resetZoomButton", () -> setZoom(1));
        zoomLabel.setId("zoomLevel");
        zoomLabel.getStyleClass().add("canvas-caption");
        Label inheritance = new Label("Inheritance / implementation");
        inheritance.getStyleClass().add("legend-inheritance");
        Label dependency = new Label("Dependency");
        dependency.getStyleClass().add("legend-dependency");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox tools = new HBox(8, inheritance, dependency, spacer, minus, zoomLabel, plus, reset);
        tools.setAlignment(Pos.CENTER_LEFT);
        tools.getStyleClass().add("canvas-controls");
        return tools;
    }

    private Button zoomButton(String text, String id, Runnable action) {
        Button button = new Button(text);
        button.setId(id);
        button.setAccessibleText(id.equals("zoomOutButton") ? "Zoom out" :
                id.equals("zoomInButton") ? "Zoom in" : "Reset zoom");
        button.getStyleClass().add("zoom-button");
        button.setOnAction(event -> action.run());
        return button;
    }

    public double getZoom() { return scale.getX(); }

    public void setZoom(double zoom) {
        if (!Double.isFinite(zoom)) throw new IllegalArgumentException("Invalid zoom");
        double value = Math.max(0.6, Math.min(1.6, zoom));
        scale.setX(value);
        scale.setY(value);
        zoomLabel.setText(Math.round(value * 100) + "%");
    }

    public void setOnClassSelected(Consumer<String> listener) {
        onClassSelected = Objects.requireNonNull(listener);
    }

    public void selectClass(String name) {
        inspectedClass = name;
        classViews.forEach((key, view) -> view.setInspected(key.equals(name)));
    }

    public void setClasses(List<ClassInfo> classes) {
        classViews.clear();
        packages.clear();
        for (ClassInfo info : classes) {
            String name = info.getQualifiedName();
            UmlClassView view = new UmlClassView(info);
            view.setFocusTraversable(true);
            view.setOnMouseClicked(event -> onClassSelected.accept(name));
            view.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                    onClassSelected.accept(name);
                    event.consume();
                }
            });
            classViews.put(name, view);
            packages.put(name, info.getPackageName());
        }
        classContainer.getChildren().setAll(classViews.values());
        selectClass(inspectedClass);
        resizeCanvas();
    }

    private void resizeCanvas() {
        if (resizing) return;
        resizing = true;
        try {
            if (canvas.getScene() != null) canvas.applyCss();
            Bounds viewport = scrollPane.getViewportBounds();
            double width = Math.max(280, viewport.getWidth());
            double height = Math.max(Math.max(180, viewport.getHeight()), canvas.prefHeight(width));
            canvas.resize(width, height);
            canvas.requestLayout();
            canvas.layout();
        } finally {
            resizing = false;
        }
    }

    private void drawBackground() {
        GraphicsContext gc = background.getGraphicsContext2D();
        double width = background.getWidth(), height = background.getHeight();
        gc.setFill(Color.web("#142429"));
        gc.fillRect(0, 0, width, height);
        gc.setFill(Color.web("#344E48"));
        for (int x = 8; x < width; x += 18) {
            for (int y = 8; y < height; y += 18) gc.fillOval(x, y, 1.3, 1.3);
        }
        gc.setFont(Font.font("Segoe UI", 10));
        // Boundaries follow contiguous package runs on each wrapped row.
        Bounds run = null;
        String runPackage = null;
        for (var entry : classViews.entrySet()) {
            Bounds bounds = entry.getValue().getBoundsInParent();
            String name = packages.get(entry.getKey());
            if (run != null && (!Objects.equals(runPackage, name)
                    || Math.abs(run.getMinY() - bounds.getMinY()) > 3)) {
                drawPackage(gc, runPackage, run);
                run = null;
            }
            if (run == null) {
                run = bounds;
                runPackage = name;
            } else {
                double minX = Math.min(run.getMinX(), bounds.getMinX());
                double minY = Math.min(run.getMinY(), bounds.getMinY());
                run = new javafx.geometry.BoundingBox(minX, minY,
                        Math.max(run.getMaxX(), bounds.getMaxX()) - minX,
                        Math.max(run.getMaxY(), bounds.getMaxY()) - minY);
            }
        }
        if (run != null) drawPackage(gc, runPackage, run);
        if (classViews.isEmpty()) {
            gc.setFill(Color.web("#B9E4D0"));
            gc.fillText("No matching classes", 24, 44);
        }
    }

    private void drawPackage(GraphicsContext gc, String name, Bounds bounds) {
        Color accent = PackagePalette.color(name);
        double x = bounds.getMinX() - 10, y = bounds.getMinY() - 24;
        double w = bounds.getWidth() + 20, h = bounds.getHeight() + 34;
        gc.setFill(accent.deriveColor(0, 1, 1, 0.04));
        gc.fillRoundRect(x, y, w, h, 14, 14);
        gc.setStroke(accent.deriveColor(0, 1, 1, 0.5));
        gc.setLineWidth(1);
        gc.setLineDashes(5, 5);
        gc.strokeRoundRect(x, y, w, h, 14, 14);
        gc.setLineDashes();
        gc.setFill(accent);
        gc.fillText(UmlText.packageName(name) + " / PACKAGE", x + 10, y + 15, Math.max(1, w - 20));
    }

    private void updateArrows() {
        arrowLayer.getChildren().clear();
        Set<List<String>> displayed = new HashSet<>();
        for (TypeReference reference : references) {
            String source = reference.getSourceClassName();
            String target = reference.getResolvedTargetName().orElse("");
            if (!classViews.containsKey(source) || !classViews.containsKey(target) || source.equals(target)) continue;
            if (!displayed.add(List.of(source, target, UmlText.relation(reference)))) continue;
            Bounds sourceBounds = classViews.get(source).getBoundsInParent();
            Bounds targetBounds = classViews.get(target).getBoundsInParent();
            Point2D sourceCenter = center(sourceBounds), targetCenter = center(targetBounds);
            if (sourceCenter.equals(targetCenter)) continue;
            UmlRelationshipArrow arrow = new UmlRelationshipArrow(reference.getKind(),
                    boundary(sourceBounds, targetCenter), boundary(targetBounds, sourceCenter));
            arrow.setManaged(false);
            arrowLayer.getChildren().add(arrow);
        }
    }

    private Point2D center(Bounds bounds) {
        return new Point2D(bounds.getCenterX(), bounds.getCenterY());
    }

    private Point2D boundary(Bounds bounds, Point2D target) {
        Point2D center = center(bounds);
        double dx = target.getX() - center.getX(), dy = target.getY() - center.getY();
        double horizontal = dx == 0 ? Double.POSITIVE_INFINITY : bounds.getWidth() / (2 * Math.abs(dx));
        double vertical = dy == 0 ? Double.POSITIVE_INFINITY : bounds.getHeight() / (2 * Math.abs(dy));
        return center.add(dx * Math.min(horizontal, vertical), dy * Math.min(horizontal, vertical));
    }
}
