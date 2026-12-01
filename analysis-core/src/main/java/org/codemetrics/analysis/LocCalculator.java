package org.codemetrics.analysis;

import org.codemetrics.model.SourceFileInfo;
import org.codemetrics.model.SourceLocation;

final class LocCalculator {

    static int count(SourceFileInfo file) {
        return file.getCodeLines().size();
    }

    static int count(
            SourceFileInfo file,
            SourceLocation location
    ) {
        if (!file.getPath().equals(location.getFilePath())) {
            throw new IllegalArgumentException(
                    "Source location belongs to a different file"
            );
        }

        int startLine = location.getStartLine();
        int endLine = location.getEndLine();

        if (startLine == endLine
                && location.getStartColumn()
                == location.getEndColumn()) {
            return 0;
        }

        if (location.getEndColumn() == 1) {
            endLine--;
        }

        int loc = 0;

        for (int line : file.getCodeLines()) {
            if (line >= startLine && line <= endLine) {
                loc++;
            }
        }

        return loc;
    }
}