package org.codemetrics.desktop;

import javafx.application.Platform;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

public final class UmlPngExporter {

    private static final double EXPORT_SCALE = 3.0;

    private static final double PADDING = 32.0;

    private static final long MAX_PIXELS = 16_000_000;

    private static final int MAX_DIMENSION = 8192;

    private static final Color BACKGROUND =
            Color.web("#13262B");

    public void write(
            UmlDiagramView diagram,
            Path destination) throws IOException {

        Objects.requireNonNull(diagram);
        Objects.requireNonNull(destination);

        if (!Platform.isFxApplicationThread()) {

            throw new IllegalStateException(
                    "PNG export must run on the JavaFX thread.");
        }

        Node canvas = findCanvas(diagram);

        diagram.applyCss();
        diagram.layout();

        canvas.applyCss();

        if (canvas instanceof Parent parent) {
            parent.layout();
        }

        Bounds bounds = calculateExportBounds(canvas);

        double scale = EXPORT_SCALE;

        int width = (int) Math.ceil(
                bounds.getWidth() * scale);

        int height = (int) Math.ceil(
                bounds.getHeight() * scale);

        if (width <= 0 || height <= 0) {

            throw new IOException(
                    "The diagram has no exportable area.");
        }

        if ((long) width * height > MAX_PIXELS
                || width > MAX_DIMENSION
                || height > MAX_DIMENSION) {

            throw new IOException(
                    "Diagram is too large for high-resolution "
                            + "PNG export. Select a smaller package.");
        }

        SnapshotParameters parameters =
                new SnapshotParameters();

        parameters.setFill(BACKGROUND);

        parameters.setTransform(
                new Scale(scale, scale));

        parameters.setViewport(
                new Rectangle2D(
                        bounds.getMinX() * scale,
                        bounds.getMinY() * scale,
                        width,
                        height));

        WritableImage snapshot = canvas.snapshot(
                parameters,
                new WritableImage(width, height));

        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_ARGB);

        int[] pixels = ((DataBufferInt)
                image.getRaster().getDataBuffer())
                .getData();

        snapshot.getPixelReader().getPixels(
                0, 0,
                width, height,
                PixelFormat.getIntArgbInstance(),
                pixels, 0, width);

        if (!ImageIO.write(
                image,
                "png",
                destination.toFile())) {

            throw new IOException(
                    "PNG image writer is unavailable.");
        }
    }

    private Node findCanvas(UmlDiagramView diagram) {

        ScrollPane scrollPane = diagram
                .getChildrenUnmodifiable()
                .stream()
                .filter(ScrollPane.class::isInstance)
                .map(ScrollPane.class::cast)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "UML canvas is unavailable."));

        Node canvas = scrollPane.getContent();

        if (canvas == null) {

            throw new IllegalStateException(
                    "No diagram available to export.");
        }

        return canvas;
    }

    private Bounds calculateExportBounds(Node canvas) {

        Bounds contentBounds = null;

        for (Node classNode :
                canvas.lookupAll(".uml-class")) {

            if (!classNode.isVisible()) {
                continue;
            }

            Bounds classBounds =
                    boundsInCanvasParent(
                            canvas, classNode);

            contentBounds = union(
                    contentBounds, classBounds);
        }

        Node arrowLayer =
                canvas.lookup("#umlArrowLayer");

        if (arrowLayer instanceof Parent parent) {

            for (Node arrow :
                    parent.getChildrenUnmodifiable()) {

                if (!arrow.isVisible()) {
                    continue;
                }

                contentBounds = union(
                        contentBounds,
                        boundsInCanvasParent(
                                canvas, arrow));
            }
        }

        Bounds canvasBounds =
                canvas.getBoundsInParent();

        if (contentBounds == null) {
            return canvasBounds;
        }

        double minX = Math.max(
                canvasBounds.getMinX(),
                contentBounds.getMinX() - PADDING);

        double minY = Math.max(
                canvasBounds.getMinY(),
                contentBounds.getMinY() - PADDING);

        double maxX = Math.min(
                canvasBounds.getMaxX(),
                contentBounds.getMaxX() + PADDING);

        double maxY = Math.min(
                canvasBounds.getMaxY(),
                contentBounds.getMaxY() + PADDING);

        return new BoundingBox(
                minX,
                minY,
                maxX - minX,
                maxY - minY);
    }

    private Bounds boundsInCanvasParent(
            Node canvas, Node element) {

        Bounds sceneBounds = element.localToScene(
                element.getBoundsInLocal());

        return canvas.getParent()
                .sceneToLocal(sceneBounds);
    }

    private Bounds union(Bounds first, Bounds second) {

        if (first == null) {
            return second;
        }

        double minX = Math.min(
                first.getMinX(), second.getMinX());

        double minY = Math.min(
                first.getMinY(), second.getMinY());

        double maxX = Math.max(
                first.getMaxX(), second.getMaxX());

        double maxY = Math.max(
                first.getMaxY(), second.getMaxY());

        return new BoundingBox(
                minX,
                minY,
                maxX - minX,
                maxY - minY);
    }
}