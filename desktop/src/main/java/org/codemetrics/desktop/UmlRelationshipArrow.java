
package org.codemetrics.desktop;

import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;

import org.codemetrics.model.TypeReferenceKind;

public class UmlRelationshipArrow extends Group {

    private final Line line = new Line();

    private final Polygon triangleHead;

    private final Polyline dependencyHead;

    private Point2D previousStart;
    private Point2D previousEnd;

    public UmlRelationshipArrow(
            TypeReferenceKind kind,
            Point2D start,
            Point2D end) {

        boolean inheritance =
                kind == TypeReferenceKind.EXTENDS
                || kind == TypeReferenceKind.INTERFACE_EXTENDS;

        boolean triangle =
                inheritance
                || kind == TypeReferenceKind.IMPLEMENTS;

        Color color = Color.web(
                triangle ? "#E4F693" : "#F5AC75");

        line.setStroke(color);
        line.setStrokeWidth(2);

        if (!inheritance) {
            line.getStrokeDashArray().setAll(7.0, 5.0);
        }

        getChildren().add(line);

        if (triangle) {

            triangleHead = new Polygon();
            dependencyHead = null;

            triangleHead.setFill(Color.web("#142429"));
            triangleHead.setStroke(color);
            triangleHead.setStrokeWidth(1.8);

            getChildren().add(triangleHead);

        } else {

            triangleHead = null;
            dependencyHead = new Polyline();

            dependencyHead.setStroke(color);
            dependencyHead.setFill(null);
            dependencyHead.setStrokeWidth(1.8);

            getChildren().add(dependencyHead);
        }

        setMouseTransparent(true);

        updatePosition(start, end);
    }

    public void updatePosition(
            Point2D start,
            Point2D end) {

        if (start.equals(previousStart)
                && end.equals(previousEnd)) {
            return;
        }

        previousStart = start;
        previousEnd = end;

        Point2D direction =
                end.subtract(start).normalize();

        Point2D perpendicular =
                new Point2D(
                        -direction.getY(),
                        direction.getX());

        Point2D base =
                end.subtract(direction.multiply(12));

        Point2D left =
                base.add(perpendicular.multiply(6));

        Point2D right =
                base.subtract(perpendicular.multiply(6));

        Point2D lineEnd =
                triangleHead != null ? base : end;

        line.setStartX(start.getX());
        line.setStartY(start.getY());

        line.setEndX(lineEnd.getX());
        line.setEndY(lineEnd.getY());

        if (triangleHead != null) {

            triangleHead.getPoints().setAll(
                    end.getX(), end.getY(),
                    left.getX(), left.getY(),
                    right.getX(), right.getY());

        } else {

            dependencyHead.getPoints().setAll(
                    left.getX(), left.getY(),
                    end.getX(), end.getY(),
                    right.getX(), right.getY());
        }
    }
}
