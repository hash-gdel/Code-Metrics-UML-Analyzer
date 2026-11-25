
package org.codemetrics.quality;

import org.codemetrics.model.ArchitectureRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ArchitectureRuleParserTest {

    private final ArchitectureRuleParser parser =
            new ArchitectureRuleParser();

    // Test 1: A valid rule
    @Test
    void testValidRule() {
        List<ArchitectureRule> rules =
                parser.parseLines(List.of("forbid ui -> database"));

        assertEquals(1, rules.size());
        assertEquals("ui", rules.get(0).getSourcePackage());
        assertEquals("database", rules.get(0).getTargetPackage());
    }

    // Test 2: Extra spaces and dotted package names
    @Test
    void testSpacesAndDottedPackages() {
        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "  forbid   com.app.ui  ->  com.app.database  "
        ));

        assertEquals(1, rules.size());
        assertEquals(
                "com.app.ui",
                rules.get(0).getSourcePackage()
        );
        assertEquals(
                "com.app.database",
                rules.get(0).getTargetPackage()
        );
    }

    // Test 3: Blank lines and comments
    @Test
    void testBlankLinesCommentsAndLineNumbers() {
        List<ArchitectureRule> rules = parser.parseLines(List.of(
                "# Comment",
                "",
                "forbid ui -> database",
                "# Another comment",
                "forbid service -> ui"
        ));

        assertEquals(2, rules.size());

        assertEquals("ui", rules.get(0).getSourcePackage());
        assertEquals("database", rules.get(0).getTargetPackage());

        assertEquals("service", rules.get(1).getSourcePackage());
        assertEquals("ui", rules.get(1).getTargetPackage());
    }

    // Test 4: Invalid syntax with correct line number
    @Test
    void testMalformedRuleIsRejected() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> parser.parseLines(List.of(
                        "# comment",
                        "forbid ui database"
                ))
        );

        assertTrue(error.getMessage().contains("line 2"));
    }

    // Test 5: Missing package and unsupported wildcard
    @Test
    void testMissingPackageAndWildcardsAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> parser.parseLines(List.of(
                        "forbid ui ->"
                ))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> parser.parseLines(List.of(
                        "forbid ui.* -> database"
                ))
        );
    }

    // Test 6: Read rules from a real text file
    @Test
    void testReadsRulesFromTextFile(@TempDir Path folder)
            throws IOException {

        Path file = folder.resolve("architecture-rules.txt");

        Files.writeString(
                file,
                "# header\nforbid ui -> database"
        );

        List<ArchitectureRule> rules = parser.parse(file);

        assertEquals(1, rules.size());
        assertEquals("ui", rules.get(0).getSourcePackage());
        assertEquals("database", rules.get(0).getTargetPackage());
    }

    // Test 7: Duplicate rule with both line numbers
    @Test
    void testDuplicateRuleIsRejectedWithLineNumbers() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> parser.parseLines(List.of(
                        "forbid ui -> database",
                        "# comment",
                        "forbid ui -> database"
                ))
        );

        assertTrue(error.getMessage().contains("line 3"));
        assertTrue(error.getMessage().contains("line 1"));
    }
}
