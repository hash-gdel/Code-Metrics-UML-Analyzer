
package org.codemetrics.model;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class SourceFileInfo {
    private final Path path;
    private final String packageName;
    private final Set<Integer> codeLines;

    public SourceFileInfo(Path path, String packageName,
                          Set<Integer> codeLines) {
        this.path = Objects.requireNonNull(path);
        this.packageName = Objects.requireNonNull(packageName);

        TreeSet<Integer> copy =
                new TreeSet<>(Objects.requireNonNull(codeLines));

        if (copy.stream().anyMatch(line -> line < 1)) {
            throw new IllegalArgumentException(
                "Line numbers must be positive"
            );
        }

        this.codeLines = Collections.unmodifiableSet(copy);
    }

    public Path getPath() { return path; }
    public String getPackageName() { return packageName; }
    public Set<Integer> getCodeLines() { return codeLines; }
}
