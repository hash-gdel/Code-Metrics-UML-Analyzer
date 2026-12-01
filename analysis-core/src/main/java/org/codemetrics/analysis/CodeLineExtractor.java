package org.codemetrics.analysis;

import java.util.Set;
import java.util.TreeSet;

final class CodeLineExtractor {

    static Set<Integer> extract(String source) {
        Set<Integer> codeLines = new TreeSet<>();

        String[] lines = source.split("\\r\\n|\\r|\\n", -1);

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();

            if (line.isEmpty() || line.startsWith("//")) {
                continue;
            }

            codeLines.add(i + 1);
        }

        return codeLines;
    }
}