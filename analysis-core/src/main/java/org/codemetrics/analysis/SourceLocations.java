package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.Optional;

import org.codemetrics.model.SourceLocation;

import com.sun.source.tree.LineMap;

final class SourceLocations {

    private SourceLocations() {
    }

    static Optional<SourceLocation> fromOffsets(
            Path filePath,
            LineMap lineMap,
            long start,
            long end
    ) {
        if (lineMap == null || start < 0 || end < start) {
            return Optional.empty();
        }

        long startLine = lineMap.getLineNumber(start);
        long startColumn = lineMap.getColumnNumber(start);
        long endLine = lineMap.getLineNumber(end);
        long endColumn = lineMap.getColumnNumber(end);

        if (startLine < 1 || startColumn < 1
                || endLine < startLine || endColumn < 1
                || (endLine == startLine
                    && endColumn < startColumn)
                || startLine > Integer.MAX_VALUE
                || startColumn > Integer.MAX_VALUE
                || endLine > Integer.MAX_VALUE
                || endColumn > Integer.MAX_VALUE) {

            return Optional.empty();
        }

        return Optional.of(new SourceLocation(
                filePath,
                (int) startLine,
                (int) startColumn,
                (int) endLine,
                (int) endColumn
        ));
    }
}