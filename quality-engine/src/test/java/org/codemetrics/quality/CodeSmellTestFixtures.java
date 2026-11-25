
package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class CodeSmellTestFixtures {

    private CodeSmellTestFixtures() {
    }

    static ClassInfo createClass(
            String className,
            SourceLocation location,
            MethodInfo... methods) {

        String packageName = className.contains(".")
                ? className.substring(
                0, className.lastIndexOf('.'))
                : "";

        return new ClassInfo(
                className,
                packageName,
                TypeKind.CLASS,
                Set.of(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(methods),
                location
        );
    }

    static ProjectModel projectWithClasses(
            ClassInfo... classes) {

        return new ProjectModel(
                Path.of("."),
                List.of(),
                List.of(classes),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    static void assertSameCoordinates(
            SourceLocation expected,
            SourceLocation actual) {

        assertEquals(
                expected.getFilePath(),
                actual.getFilePath()
        );

        assertEquals(
                expected.getStartLine(),
                actual.getStartLine()
        );

        assertEquals(
                expected.getStartColumn(),
                actual.getStartColumn()
        );

        assertEquals(
                expected.getEndLine(),
                actual.getEndLine()
        );

        assertEquals(
                expected.getEndColumn(),
                actual.getEndColumn()
        );
    }
}
