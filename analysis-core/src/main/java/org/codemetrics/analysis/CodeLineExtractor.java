package org.codemetrics.analysis;

import java.util.Set;
import java.util.TreeSet;

final class CodeLineExtractor {

    private enum State {
        CODE,
        BLOCK_COMMENT,
        STRING,
        CHARACTER,
        TEXT_BLOCK
    }

    static Set<Integer> extract(String source) {
        Set<Integer> codeLines = new TreeSet<>();
        String[] lines = source.split("\\r\\n|\\r|\\n", -1);
        State state = State.CODE;

        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String line = lines[lineIndex];
            boolean hasCode = false;

            for (int i = 0; i < line.length(); i++) {
                char current = line.charAt(i);

                if (state == State.BLOCK_COMMENT) {
                    if (line.startsWith("*/", i)) {
                        state = State.CODE;
                        i++;
                    }
                    continue;
                }

                if (state != State.CODE) {
                    if (!Character.isWhitespace(current)) {
                        hasCode = true;
                    }

                    if (current == '\\' && i + 1 < line.length()) {
                        i++;
                        continue;
                    }

                    if (state == State.TEXT_BLOCK
                            && line.startsWith("\"\"\"", i)) {
                        state = State.CODE;
                        i += 2;
                    } else if (state == State.STRING && current == '"') {
                        state = State.CODE;
                    } else if (state == State.CHARACTER && current == '\'') {
                        state = State.CODE;
                    }

                    continue;
                }

                if (Character.isWhitespace(current)) {
                    continue;
                }

                if (line.startsWith("//", i)) {
                    break;
                }

                if (line.startsWith("/*", i)) {
                    state = State.BLOCK_COMMENT;
                    i++;
                    continue;
                }

                hasCode = true;

                if (line.startsWith("\"\"\"", i)) {
                    state = State.TEXT_BLOCK;
                    i += 2;
                } else if (current == '"') {
                    state = State.STRING;
                } else if (current == '\'') {
                    state = State.CHARACTER;
                }
            }

            if (hasCode) {
                codeLines.add(lineIndex + 1);
            }

            if (state == State.STRING || state == State.CHARACTER) {
                state = State.CODE;
            }
        }

        return codeLines;
    }
}