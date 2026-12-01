package org.codemetrics.desktop;

import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import org.codemetrics.model.TypeReferenceKind;

public class UmlRelationshipArrow extends Group {
    public UmlRelationshipArrow(TypeReferenceKind kind,
                                Point2D start, Point2D end) {
        boolean inheritance = kind == TypeReferenceKind.EXTENDS
                || kind == TypeReferenceKind.INTERFACE_EXTENDS;

        boolean triangle = inheritance
                || kind == TypeReferenceKind.IMPLEMENTS;

        Color color = Color.web("#64748B");

        Point2D direction = end.subtract(start).normalize();
        Point2D perpendicular = new Point2D(
                -direction.getY(), direction.getX());

        Point2D base = end.subtract(direction.multiply(14));
        Point2D left = base.add(perpendicular.multiply(7));
        Point2D right = base.subtract(perpendicular.multiply(7));

        Point2D lineEnd = triangle ? base : end;

        Line line = new Line(
                start.getX(), start.getY(),
                lineEnd.getX(), lineEnd.getY());

        line.setStroke(color);
        line.setStrokeWidth(1.8);

        if (!inheritance) {
            line.getStrokeDashArray().setAll(7.0, 5.0);
        }

        getChildren().add(line);

        if (triangle) {
            Polygon head = new Polygon(
                    end.getX(), end.getY(),
                    left.getX(), left.getY(),
                    right.getX(), right.getY());

            head.setFill(Color.WHITE);
            head.setStroke(color);
            head.setStrokeWidth(1.8);
            getChildren().add(head);
        } else {
            Polyline head = new Polyline(
                    left.getX(), left.getY(),
                    end.getX(), end.getY(),
                    right.getX(), right.getY());

            head.setStroke(color);
            head.setStrokeWidth(1.8);
            getChildren().add(head);
        }

        setMouseTransparent(true);
    }
}
