package org.codemetrics.analysis;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CodeLineExtractorTest {

    @Test
    void countsLinesContainingCode() {
        String source = """
                class Student {
                    int grade;
                }
                """;

        assertEquals(
                Set.of(1, 2, 3),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void ignoresBlankLines() {
        String source = "class Student {\n\n    \n}\n";

        assertEquals(
                Set.of(1, 4),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void ignoresSingleLineComments() {
        String source = """
                class Student {
                    // Student grade
                    int grade;
                    // End of class
                }
                """;

        assertEquals(
                Set.of(1, 3, 5),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void countsCodeWithInlineComments() {
        String source = """
                class Student {
                    int grade; // Student grade
                }
                """;

        assertEquals(
                Set.of(1, 2, 3),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void returnsEmptySetForEmptySource() {
        assertEquals(
                Set.of(),
                CodeLineExtractor.extract("")
        );
    }

    @Test
    void returnsEmptySetForCommentOnlySource() {
        String source = """
                // First comment
                // Second comment
                """;

        assertEquals(
                Set.of(),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void supportsWindowsLineEndings() {
        String source = "class Student {\r\n\r\n}\r\n";

        assertEquals(
                Set.of(1, 3),
                CodeLineExtractor.extract(source)
        );
    }
}