package org.codemetrics.desktop;

import javafx.scene.paint.Color;

final class PackagePalette {
    private static final String[] COLORS = {
            "#F5AC75", "#B8C9F3", "#B9E4D0", "#E4F693"
    };

    private PackagePalette() { }

    static int tone(String packageName) {
        int hash = packageName.hashCode();
        return Math.floorMod(hash ^ (hash >>> 2), COLORS.length);
    }

    static Color color(String packageName) {
        return Color.web(COLORS[tone(packageName)]);
    }
}
