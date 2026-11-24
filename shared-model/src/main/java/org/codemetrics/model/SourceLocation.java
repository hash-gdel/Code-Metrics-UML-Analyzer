
package org.codemetrics.model;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Represents a source range using one-based line and column numbers.
 * The start position is inclusive and the end position is exclusive.
 */
public final class SourceLocation {
    private final Path filePath;
    private final int startLine;
    private final int startColumn;
    private final int endLine;
    private final int endColumn;

    public SourceLocation(Path filePath, int startLine,
                          int startColumn, int endLine,
                          int endColumn) {
        this.filePath = Objects.requireNonNull(filePath);

        if (startLine < 1 || startColumn < 1 ||
            endLine < startLine || endColumn < 1 ||
            (endLine == startLine && endColumn < startColumn)) {
            throw new IllegalArgumentException("Invalid source location");
        }

        this.startLine = startLine;
        this.startColumn = startColumn;
        this.endLine = endLine;
        this.endColumn = endColumn;
    }

    public Path getFilePath() { return filePath; }
    public int getStartLine() { return startLine; }
    public int getStartColumn() { return startColumn; }
    public int getEndLine() { return endLine; }
    public int getEndColumn() { return endColumn; }
}
