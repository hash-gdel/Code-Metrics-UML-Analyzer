
package org.codemetrics.desktop;

import javafx.geometry.*;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.transform.Scale;

import org.codemetrics.model.*;

import java.util.*;
import java.util.function.Consumer;

public class UmlDiagramView extends VBox {

    private final FlowPane classContainer;
    private final Pane arrowLayer;
    private final Pane packageLayer;
    private final StackPane canvas;
    private final ScrollPane scrollPane;

    private final Scale scale =
            new Scale(1, 1, 0, 0);

    private final Label zoomLabel =
            new Label("100%");

    private final List<TypeReference> references;

    private final Map<String, UmlClassView> classViews =
            new LinkedHashMap<>();

    private final Map<String, String> packages =
            new LinkedHashMap<>();

    private final Map<List<String>, UmlRelationshipArrow>
            arrowCache = new LinkedHashMap<>();

    private final List<PackageDecoration>
            decorationCache = new ArrayList<>();

    private final Label emptyLabel =
            new Label("No matching classes");

    private Consumer<String> onClassSelected =
            name -> {};

    private String inspectedClass;
    private boolean resizing;
    private static final double EXPORT_WIDTH = 3200;

    private double exportWidth = 0;

    @FunctionalInterface
    interface ExportAction {

        void run() throws java.io.IOException;
    }

    private static final int PAGE_SIZE = 40;

    private List<ClassInfo> matchingClasses = List.of();

    private int pageIndex = 0;

    private final Button previousPage =
            new Button("Previous");

    private final Button nextPage =
            new Button("Next");

    private final Label pageLabel =
            new Label();


    private List<ClassLayout> renderedLayout;

    private record ClassLayout(
            String name,
            double x,
            double y,
            double width,
            double height) {
    }

    private record PackageDecoration(
            Rectangle border,
            Label title) {
    }

    public UmlDiagramView(List<ClassInfo> classes) {
        this(classes, List.of());
    }

    public UmlDiagramView(ProjectModel project) {
        this(
                project.getClasses(),
                project.getTypeReferences());
    }

    private UmlDiagramView(
            List<ClassInfo> classes,
            List<TypeReference> references) {

        this.references = List.copyOf(references);

        classContainer = new FlowPane();

        classContainer.setId("umlClassContainer");
        classContainer.setHgap(44);
        classContainer.setVgap(58);

        classContainer.setPadding(
                new Insets(44, 24, 30, 24));

        classContainer.setAlignment(Pos.TOP_LEFT);
        classContainer.setRowValignment(VPos.TOP);

        packageLayer = new Pane();
        packageLayer.setId("umlPackageLayer");
        packageLayer.setManaged(false);
        packageLayer.setMouseTransparent(true);

        arrowLayer = new Pane();
        arrowLayer.setId("umlArrowLayer");
        arrowLayer.setManaged(false);
        arrowLayer.setMouseTransparent(true);

        emptyLabel.setManaged(false);
        emptyLabel.setTextFill(
                Color.web("#B9E4D0"));

        canvas = new StackPane(
                packageLayer,
                classContainer,
                arrowLayer) {

            @Override
            protected void layoutChildren() {

                super.layoutChildren();

                classContainer.layout();

                packageLayer.resizeRelocate(
                        classContainer.getLayoutX(),
                        classContainer.getLayoutY(),
                        classContainer.getWidth(),
                        classContainer.getHeight());

                arrowLayer.resizeRelocate(
                        classContainer.getLayoutX(),
                        classContainer.getLayoutY(),
                        classContainer.getWidth(),
                        classContainer.getHeight());

                refreshDecorationsIfNeeded();
            }
        };

        canvas.setBackground(createBackground());

        canvas.getTransforms().add(scale);

        Group zoomContent = new Group(canvas);

        zoomContent.setAutoSizeChildren(false);

        scrollPane = new ScrollPane(zoomContent);

        scrollPane.setPannable(true);
        scrollPane.setFitToWidth(false);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.ALWAYS);

        scrollPane.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.ALWAYS);

        scrollPane.getStyleClass().add("uml-scroll");

        scrollPane.viewportBoundsProperty()
                .addListener(
                        (observable, oldValue, newValue) ->
                                resizeCanvas());

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        setMinHeight(160);
        setSpacing(0);

        getChildren().addAll(
                scrollPane, createControls(), createPageControls());

        setClasses(classes);
    }

    private HBox createPageControls() {

        previousPage.setId("previousUmlPage");
        nextPage.setId("nextUmlPage");
        pageLabel.setId("umlPageLabel");

        previousPage.setOnAction(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                renderPage();
            }
        });

        nextPage.setOnAction(event -> {
            if (pageIndex + 1 < pageCount()) {
                pageIndex++;
                renderPage();
            }
        });

        HBox controls = new HBox(
                12, previousPage, pageLabel, nextPage);

        controls.setAlignment(Pos.CENTER);
        controls.getStyleClass().add("canvas-controls");

        return controls;
    }

    private int pageCount() {

        return Math.max(1,
                (matchingClasses.size() + PAGE_SIZE - 1)
                        / PAGE_SIZE);
    }

    private void updatePagination() {

        pageLabel.setText(
                "Page " + (pageIndex + 1)
                        + " of " + pageCount());

        previousPage.setDisable(pageIndex == 0);

        nextPage.setDisable(
                pageIndex + 1 >= pageCount());
    }

    private Background createBackground() {

        WritableImage tile =
                new WritableImage(18, 18);

        tile.getPixelWriter().setColor(
                8, 8, Color.web("#344E48"));

        BackgroundFill fill = new BackgroundFill(
                Color.web("#142429"),
                CornerRadii.EMPTY,
                Insets.EMPTY);

        BackgroundImage pattern = new BackgroundImage(
                tile,
                BackgroundRepeat.REPEAT,
                BackgroundRepeat.REPEAT,
                BackgroundPosition.DEFAULT,
                BackgroundSize.DEFAULT);

        return new Background(
                List.of(fill),
                List.of(pattern));
    }

    private HBox createControls() {

        Button minus = zoomButton(
                "-", "zoomOutButton",
                () -> setZoom(getZoom() - 0.2));

        Button plus = zoomButton(
                "+", "zoomInButton",
                () -> setZoom(getZoom() + 0.2));

        Button reset = zoomButton(
                "Reset", "resetZoomButton",
                () -> setZoom(1));

        zoomLabel.setId("zoomLevel");

        zoomLabel.getStyleClass()
                .add("canvas-caption");

        Label inheritance = new Label(
                "Inheritance / implementation");

        inheritance.getStyleClass()
                .add("legend-inheritance");

        Label dependency = new Label("Dependency");

        dependency.getStyleClass()
                .add("legend-dependency");

        Region spacer = new Region();

        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox tools = new HBox(
                8, inheritance, dependency,
                spacer, minus, zoomLabel, plus, reset);

        tools.setAlignment(Pos.CENTER_LEFT);

        tools.getStyleClass().add("canvas-controls");

        return tools;
    }

    private Button zoomButton(
            String text,
            String id,
            Runnable action) {

        Button button = new Button(text);

        button.setId(id);

        button.setAccessibleText(
                id.equals("zoomOutButton")
                        ? "Zoom out"
                        : id.equals("zoomInButton")
                                ? "Zoom in"
                                : "Reset zoom");

        button.getStyleClass().add("zoom-button");

        button.setOnAction(event -> action.run());

        return button;
    }

    public double getZoom() {
        return scale.getX();
    }

    public void setZoom(double zoom) {

        if (!Double.isFinite(zoom)) {
            throw new IllegalArgumentException(
                    "Invalid zoom");
        }

        double value = Math.max(
                0.6, Math.min(1.6, zoom));

        scale.setX(value);
        scale.setY(value);

        zoomLabel.setText(
                Math.round(value * 100) + "%");
    }

    public void setOnClassSelected(
            Consumer<String> listener) {

        onClassSelected =
                Objects.requireNonNull(listener);
    }

    public void selectClass(String name) {

        inspectedClass = name;

        if (name != null) {

            for (int i = 0; i < matchingClasses.size(); i++) {

                if (name.equals(
                        matchingClasses.get(i).getQualifiedName())) {

                    int targetPage = i / PAGE_SIZE;

                    if (targetPage != pageIndex) {

                        pageIndex = targetPage;
                        renderPage();
                        return;
                    }

                    break;
                }
            }
        }

        updateSelection();
    }

    private void updateSelection() {

        classViews.forEach(
                (key, view) ->
                        view.setInspected(
                                key.equals(inspectedClass)));
    }

    public void setClasses(List<ClassInfo> classes) {

        matchingClasses = List.copyOf(classes);

        pageIndex = 0;

        renderPage();
    }

    private void renderPage() {

        int start = pageIndex * PAGE_SIZE;

        int end = Math.min(
                start + PAGE_SIZE,
                matchingClasses.size());

        List<ClassInfo> classes =
                matchingClasses.subList(start, end);


        renderedLayout = null;

        classViews.clear();
        packages.clear();

        for (ClassInfo info : classes) {

            String name = info.getQualifiedName();

            UmlClassView view =
                    new UmlClassView(info);

            view.setFocusTraversable(true);

            view.setOnMouseClicked(
                    event -> onClassSelected.accept(name));

            view.setOnKeyPressed(event -> {

                if (event.getCode() == KeyCode.ENTER
                        || event.getCode() == KeyCode.SPACE) {

                    onClassSelected.accept(name);
                    event.consume();
                }
            });

            classViews.put(name, view);
            packages.put(name, info.getPackageName());
        }

        while (decorationCache.size() > classViews.size()) {

            decorationCache.remove(
                    decorationCache.size() - 1);
        }

        classContainer.getChildren()
                .setAll(classViews.values());

        updateSelection();
        updatePagination();
        resizeCanvas();
        scrollPane.setVvalue(0);
    }

    void withExportLayout(ExportAction action)
            throws java.io.IOException {

        Objects.requireNonNull(action);

        double originalZoom = getZoom();

        double originalWidth = exportWidth;

        double originalH = scrollPane.getHvalue();
        double originalV = scrollPane.getVvalue();

        try {

            exportWidth = EXPORT_WIDTH;

            setZoom(1.0);

            resizeCanvas();

            action.run();

        } finally {

            exportWidth = originalWidth;

            setZoom(originalZoom);

            resizeCanvas();

            scrollPane.setHvalue(originalH);
            scrollPane.setVvalue(originalV);
        }
    }

    private void resizeCanvas() {

        if (resizing) {
            return;
        }

        resizing = true;

        try {

            if (canvas.getScene() != null) {
                canvas.applyCss();
            }

            Bounds viewport =
                    scrollPane.getViewportBounds();

            double width = exportWidth > 0
                    ? exportWidth
                    : Math.max(280, viewport.getWidth());

            double height = Math.max(
                    Math.max(180, viewport.getHeight()),
                    canvas.prefHeight(width));

            canvas.resize(width, height);

            canvas.requestLayout();
            canvas.layout();

        } finally {

            resizing = false;
        }
    }

    private void refreshDecorationsIfNeeded() {

        List<ClassLayout> current =
                new ArrayList<>();

        for (var entry : classViews.entrySet()) {

            Bounds bounds = entry.getValue()
                    .getBoundsInParent();

            current.add(new ClassLayout(
                    entry.getKey(),
                    bounds.getMinX(),
                    bounds.getMinY(),
                    bounds.getWidth(),
                    bounds.getHeight()));
        }

        if (current.equals(renderedLayout)) {
            return;
        }

        renderedLayout = List.copyOf(current);

        updatePackageDecorations();
        updateArrows();
    }

    private void updatePackageDecorations() {

        List<Node> visible = new ArrayList<>();

        Bounds run = null;
        String runPackage = null;

        int index = 0;

        for (var entry : classViews.entrySet()) {

            Bounds bounds = entry.getValue()
                    .getBoundsInParent();

            String name = packages.get(entry.getKey());

            if (run != null
                    && (!Objects.equals(runPackage, name)
                    || Math.abs(run.getMinY()
                            - bounds.getMinY()) > 3)) {

                addPackageDecoration(
                        visible, index++, runPackage, run);

                run = null;
            }

            if (run == null) {

                run = bounds;
                runPackage = name;

            } else {

                double minX = Math.min(
                        run.getMinX(), bounds.getMinX());

                double minY = Math.min(
                        run.getMinY(), bounds.getMinY());

                run = new BoundingBox(
                        minX,
                        minY,
                        Math.max(
                                run.getMaxX(),
                                bounds.getMaxX()) - minX,
                        Math.max(
                                run.getMaxY(),
                                bounds.getMaxY()) - minY);
            }
        }

        if (run != null) {

            addPackageDecoration(
                    visible, index, runPackage, run);
        }

        if (classViews.isEmpty()) {

            emptyLabel.autosize();
            emptyLabel.relocate(24, 30);

            visible.add(emptyLabel);
        }

        if (!packageLayer.getChildren().equals(visible)) {

            packageLayer.getChildren().setAll(visible);
        }
    }

    private PackageDecoration createDecoration() {

        Rectangle border = new Rectangle();

        border.setManaged(false);
        border.setArcWidth(14);
        border.setArcHeight(14);
        border.setStrokeWidth(1);

        border.getStrokeDashArray()
                .setAll(5.0, 5.0);

        Label title = new Label();

        title.setManaged(false);
        title.setFont(Font.font("Segoe UI", 10));

        return new PackageDecoration(border, title);
    }

    private void addPackageDecoration(
            List<Node> visible,
            int index,
            String name,
            Bounds bounds) {

        while (decorationCache.size() <= index) {

            decorationCache.add(createDecoration());
        }

        PackageDecoration decoration =
                decorationCache.get(index);

        Rectangle border = decoration.border();
        Label title = decoration.title();

        Color accent = PackagePalette.color(name);

        double x = bounds.getMinX() - 10;
        double y = bounds.getMinY() - 24;

        double width = bounds.getWidth() + 20;
        double height = bounds.getHeight() + 34;

        border.setX(x);
        border.setY(y);
        border.setWidth(width);
        border.setHeight(height);

        border.setFill(
                accent.deriveColor(0, 1, 1, 0.04));

        border.setStroke(
                accent.deriveColor(0, 1, 1, 0.5));

        title.setText(
                UmlText.packageName(name) + " / PACKAGE");

        title.setTextFill(accent);

        title.resizeRelocate(
                x + 10,
                y + 2,
                Math.max(1, width - 20),
                18);

        visible.add(border);
        visible.add(title);
    }

    private void updateArrows() {

        Set<List<String>> displayed =
                new HashSet<>();

        List<Node> visible =
                new ArrayList<>();

        for (TypeReference reference : references) {

            String source =
                    reference.getSourceClassName();

            String target =
                    reference.getResolvedTargetName()
                            .orElse("");

            if (!classViews.containsKey(source)
                    || !classViews.containsKey(target)
                    || source.equals(target)) {

                continue;
            }

            List<String> key = List.of(
                    source,
                    target,
                    UmlText.relation(reference));

            if (!displayed.add(key)) {
                continue;
            }

            Bounds sourceBounds =
                    classViews.get(source)
                            .getBoundsInParent();

            Bounds targetBounds =
                    classViews.get(target)
                            .getBoundsInParent();

            Point2D sourceCenter =
                    center(sourceBounds);

            Point2D targetCenter =
                    center(targetBounds);

            if (sourceCenter.equals(targetCenter)) {
                continue;
            }

            Point2D start =
                    boundary(sourceBounds, targetCenter);

            Point2D end =
                    boundary(targetBounds, sourceCenter);

            UmlRelationshipArrow arrow =
                    arrowCache.get(key);

            if (arrow == null) {

                arrow = new UmlRelationshipArrow(
                        reference.getKind(), start, end);

                arrow.setManaged(false);

                arrowCache.put(key, arrow);

            } else {

                arrow.updatePosition(start, end);
            }

            visible.add(arrow);
        }

        arrowCache.keySet().retainAll(displayed);

        if (!arrowLayer.getChildren().equals(visible)) {

            arrowLayer.getChildren().setAll(visible);
        }
    }

    private Point2D center(Bounds bounds) {

        return new Point2D(
                bounds.getCenterX(),
                bounds.getCenterY());
    }

    private Point2D boundary(
            Bounds bounds, Point2D target) {

        Point2D center = center(bounds);

        double dx = target.getX() - center.getX();
        double dy = target.getY() - center.getY();

        double horizontal = dx == 0
                ? Double.POSITIVE_INFINITY
                : bounds.getWidth() / (2 * Math.abs(dx));

        double vertical = dy == 0
                ? Double.POSITIVE_INFINITY
                : bounds.getHeight() / (2 * Math.abs(dy));

        double factor = Math.min(horizontal, vertical);

        return center.add(
                dx * factor,
                dy * factor);
    }
}
