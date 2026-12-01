package org.codemetrics.desktop;

import javafx.geometry.Point2D;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import org.codemetrics.model.TypeReferenceKind;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UmlRelationshipArrowTest {
    private final Point2D start = new Point2D(20, 50);
    private final Point2D end = new Point2D(200, 50);

    @Test
    void inheritanceUsesSolidLineAndTriangle() {
        UmlRelationshipArrow arrow = new UmlRelationshipArrow(
                TypeReferenceKind.EXTENDS, start, end);

        assertTrue(line(arrow).getStrokeDashArray().isEmpty());
        assertInstanceOf(Polygon.class,
                arrow.getChildren().get(1));
    }
    @Test
    void implementationUsesDashedLineAndTriangle() {
        UmlRelationshipArrow arrow = new UmlRelationshipArrow(
                TypeReferenceKind.IMPLEMENTS, start, end);

        assertFalse(line(arrow).getStrokeDashArray().isEmpty());
        assertInstanceOf(Polygon.class,
                arrow.getChildren().get(1));
    }
    @Test
    void dependencyUsesDashedLineAndOpenArrow() {
        UmlRelationshipArrow arrow = new UmlRelationshipArrow(
                TypeReferenceKind.PARAMETER_TYPE, start, end);

        assertFalse(line(arrow).getStrokeDashArray().isEmpty());
        assertInstanceOf(Polyline.class,
                arrow.getChildren().get(1));
    }
    @Test
    void arrowStartsAtSource() {
        UmlRelationshipArrow arrow = new UmlRelationshipArrow(
                TypeReferenceKind.EXTENDS, start, end);

        assertEquals(start.getX(), line(arrow).getStartX());
        assertEquals(start.getY(), line(arrow).getStartY());
    }
    @Test
    void arrowHeadPointsToTarget() {
        UmlRelationshipArrow arrow = new UmlRelationshipArrow(
                TypeReferenceKind.EXTENDS, start, end);

        Polygon head = (Polygon) arrow.getChildren().get(1);

        assertEquals(end.getX(), head.getPoints().get(0), 0.001);
        assertEquals(end.getY(), head.getPoints().get(1), 0.001);
    }
    private Line line(UmlRelationshipArrow arrow) {
        return (Line) arrow.getChildren().get(0);
    }
}
