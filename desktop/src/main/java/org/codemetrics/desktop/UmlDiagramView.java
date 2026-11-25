package org.codemetrics.desktop;

import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import org.codemetrics.model.*;
import java.util.*;

public class UmlDiagramView extends VBox {
    private final FlowPane classContainer;
    private final Pane arrowLayer;
    private final StackPane canvas;
    private final List<TypeReference> references;
    private final Map<String, UmlClassView> classViews =
            new LinkedHashMap<>();

    public UmlDiagramView(List<ClassInfo> classes) {
        this(classes, List.of());
    }

    public UmlDiagramView(ProjectModel project) {
        this(project.getClasses(), project.getTypeReferences());
    }

    private UmlDiagramView(List<ClassInfo> classes,
                           List<TypeReference> references) {
        this.references = List.copyOf(references);

        classContainer = new FlowPane();
        classContainer.setId("umlClassContainer");
        classContainer.setHgap(60);
        classContainer.setVgap(60);
        classContainer.setPadding(new Insets(24));
        classContainer.setAlignment(Pos.TOP_LEFT);

        arrowLayer = new Pane();
        arrowLayer.setId("umlArrowLayer");
        arrowLayer.setManaged(false);
        arrowLayer.setMouseTransparent(true);

        canvas = new StackPane(classContainer, arrowLayer) {
            @Override
            protected void layoutChildren() {
                super.layoutChildren();
                classContainer.layout();
                arrowLayer.resizeRelocate(
                        classContainer.getLayoutX(),
                        classContainer.getLayoutY(),
                        classContainer.getWidth(),
                        classContainer.getHeight());
                updateArrows();
            }
        };

        ScrollPane scrollPane = new ScrollPane(canvas);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("uml-scroll");

        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        getChildren().add(scrollPane);

        setClasses(classes);
    }

    public void setClasses(List<ClassInfo> classes) {
        classViews.clear();

        for (ClassInfo info : classes) {
            classViews.put(info.getQualifiedName(),
                    new UmlClassView(info));
        }

        classContainer.getChildren().setAll(classViews.values());

        canvas.requestLayout();

        if (canvas.getScene() != null) {
            canvas.applyCss();
            canvas.layout();
        }
    }

    private void updateArrows() {
        arrowLayer.getChildren().clear();
        Set<List<String>> displayed = new HashSet<>();

        for (TypeReference reference : references) {
            String source = reference.getSourceClassName();
            String target = reference.getResolvedTargetName()
                    .orElse("");

            if (!classViews.containsKey(source)
                    || !classViews.containsKey(target)
                    || source.equals(target)) {
                continue;
            }

            String relation = switch (reference.getKind()) {
                case EXTENDS, INTERFACE_EXTENDS -> "extends";
                case IMPLEMENTS -> "implements";
                default -> "uses";
            };

            if (!displayed.add(List.of(source, target, relation))) {
                continue;
            }

            Bounds sourceBounds =
                    classViews.get(source).getBoundsInParent();
            Bounds targetBounds =
                    classViews.get(target).getBoundsInParent();

            Point2D sourceCenter = center(sourceBounds);
            Point2D targetCenter = center(targetBounds);

            if (sourceCenter.equals(targetCenter)) {
                continue;
            }

            Point2D start = boundary(sourceBounds, targetCenter);
            Point2D end = boundary(targetBounds, sourceCenter);

            UmlRelationshipArrow arrow =
                    new UmlRelationshipArrow(
                            reference.getKind(), start, end);

            arrow.setManaged(false);
            arrowLayer.getChildren().add(arrow);
        }
    }

    private Point2D center(Bounds bounds) {
        return new Point2D(bounds.getCenterX(),
                bounds.getCenterY());
    }

    private Point2D boundary(Bounds bounds, Point2D target) {
        Point2D center = center(bounds);

        double dx = target.getX() - center.getX();
        double dy = target.getY() - center.getY();

        double horizontal = dx == 0 ? Double.POSITIVE_INFINITY
                : bounds.getWidth() / (2 * Math.abs(dx));

        double vertical = dy == 0 ? Double.POSITIVE_INFINITY
                : bounds.getHeight() / (2 * Math.abs(dy));

        double scale = Math.min(horizontal, vertical);

        return center.add(dx * scale, dy * scale);
    }
}
