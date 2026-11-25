
package org.codemetrics.quality;

import org.codemetrics.model.ArchitectureRule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ArchitectureRuleParser {

    // Exact package names only: no wildcards or partial matching.
    private static final Pattern RULE_PATTERN = Pattern.compile(
            "^forbid\\s+([a-zA-Z_$][\\w$]*(?:\\.[a-zA-Z_$][\\w$]*)*)\\s*->\\s*" +
                    "([a-zA-Z_$][\\w$]*(?:\\.[a-zA-Z_$][\\w$]*)*)$"
    );

    public List<ArchitectureRule> parse(Path path) throws IOException {
        Objects.requireNonNull(path);
        return parseLines(Files.readAllLines(path));
    }

    public List<ArchitectureRule> parseLines(List<String> lines) {
        Objects.requireNonNull(lines);

        List<ArchitectureRule> rules = new ArrayList<>();

        // Maps each rule to the line where it first appeared.
        Map<String, Integer> seen = new HashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = Objects.requireNonNull(lines.get(i)).trim();
            int lineNumber = i + 1;

            // Ignore blank lines and full-line comments.
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            Matcher matcher = RULE_PATTERN.matcher(line);

            if (!matcher.matches()) {
                throw new IllegalArgumentException(
                        "Invalid architecture rule at line "
                                + lineNumber + ": " + line
                );
            }

            String source = matcher.group(1);
            String target = matcher.group(2);

            String key = source + "->" + target;

            Integer firstLine = seen.putIfAbsent(key, lineNumber);

            if (firstLine != null) {
                throw new IllegalArgumentException(
                        "Duplicate architecture rule at line "
                                + lineNumber
                                + " (first declared at line "
                                + firstLine + ")"
                );
            }

            // Use the ArchitectureRule class from shared-model.
            rules.add(new ArchitectureRule(source, target));
        }

        return List.copyOf(rules);
    }
}
