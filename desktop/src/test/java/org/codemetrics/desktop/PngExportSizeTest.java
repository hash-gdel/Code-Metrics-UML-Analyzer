
package org.codemetrics.desktop;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PngExportSizeTest {

    @Test
    void preservesHighResolutionForSmallDiagrams()
            throws IOException {

        var size = UmlPngExporter.fitExportSize(
                800, 600);

        assertEquals(3.0, size.scale(), 0.001);
        assertEquals(2400, size.width());
        assertEquals(1800, size.height());
    }

    @Test
    void reducesResolutionForTallDiagrams()
            throws IOException {

        var size = UmlPngExporter.fitExportSize(
                1000, 10000);

        assertTrue(size.scale() < 3.0);
        assertTrue(size.scale() > 0);

        assertTrue(size.height() <= 8192);
        assertTrue(size.width() <= 8192);

        assertTrue(
                (long) size.width() * size.height()
                        <= 16_000_000);
    }

    @Test
    void respectsMaximumPixelCount()
            throws IOException {

        var size = UmlPngExporter.fitExportSize(
                2000, 2000);

        assertEquals(2.0, size.scale(), 0.001);

        assertTrue(
                (long) size.width() * size.height()
                        <= 16_000_000);
    }

    @Test
    void preservesAspectRatio()
            throws IOException {

        var size = UmlPngExporter.fitExportSize(
                1000, 5000);

        assertEquals(
                0.2,
                (double) size.width() / size.height(),
                0.001);
    }

    @Test
    void respectsLimitsAfterRounding()
            throws IOException {

        var size = UmlPngExporter.fitExportSize(
                1234.56, 7890.12);

        assertTrue(size.width() > 0);
        assertTrue(size.height() > 0);

        assertTrue(size.width() <= 8192);
        assertTrue(size.height() <= 8192);

        assertTrue(
                (long) size.width() * size.height()
                        <= 16_000_000);
    }

    @Test
    void rejectsInvalidDimensions() {

        assertThrows(IOException.class,
                () -> UmlPngExporter.fitExportSize(0, 500));

        assertThrows(IOException.class,
                () -> UmlPngExporter.fitExportSize(500, -1));

        assertThrows(IOException.class,
                () -> UmlPngExporter.fitExportSize(
                        Double.NaN, 500));
    }
}
