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

    @Test
    void ignoresMultilineComments() {
        String source = """
                class Student {
                    /**
                     * Student information
                     */
                }
                """;

        assertEquals(
                Set.of(1, 5),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void countsCodeBeforeAndAfterBlockComments() {
        String source = """
                /* comment */ int x;
                int y; /* start
                end */ int z;
                /* first */ /* second */
                // comment
                """;

        assertEquals(
                Set.of(1, 2, 3),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void preservesCommentMarkersInsideStrings() {
        String source =
                "String url = \"https://example.com\";\n"
                + "String text = \"/* not a comment */\";\n"
                + "int value = 1;\n";

        assertEquals(
                Set.of(1, 2, 3),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void handlesEscapedQuotes() {
        String source =
                "String text = \"\\\"/* not a comment\";\n"
                + "int value = 1;\n"
                + "/* comment */\n";

        assertEquals(
                Set.of(1, 2),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void handlesCharacterLiterals() {
        String source =
                "char quote = '\\''; /* comment\n"
                + "ignored\n"
                + "*/ int value = 1;\n"
                + "char slash = '/';\n";

        assertEquals(
                Set.of(1, 3, 4),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void countsNonblankTextBlockLines() {
        String source = String.join("\n",
                "String text = \"\"\"",
                "    // text",
                "    /* text */",
                "",
                "    \"\"\";",
                "/* comment */",
                "int value = 1;"
        );

        assertEquals(
                Set.of(1, 2, 3, 5, 7),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void handlesEscapedTextBlockDelimiters() {
        String source = String.join("\n",
                "String text = \"\"\"",
                "    \\\"\"\"",
                "    // still text",
                "    \"\"\";",
                "/* comment */"
        );

        assertEquals(
                Set.of(1, 2, 3, 4),
                CodeLineExtractor.extract(source)
        );
    }

    @Test
    void handlesMultilineCommentsOnWindows() {
        String source =
                "/* comment\r\n"
                + "ignored\r\n"
                + "*/ int value = 1;\r\n";

        assertEquals(
                Set.of(3),
                CodeLineExtractor.extract(source)
        );
    }
}