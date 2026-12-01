package org.codemetrics.analysis;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.SourceLocation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CyclomaticComplexityCalculatorTest {

    @Test
    void calculatesStraightLineComplexity() {
        MethodInfo method = createMethod(
                MemberKind.METHOD,
                Set.of(),
                0
        );

        assertEquals(
                OptionalInt.of(1),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void calculatesComplexityFromDecisionPoints() {
        MethodInfo method = createMethod(
                MemberKind.METHOD,
                Set.of(),
                2
        );

        assertEquals(
                OptionalInt.of(3),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void calculatesConstructorComplexity() {
        MethodInfo constructor = createMethod(
                MemberKind.CONSTRUCTOR,
                Set.of(),
                2
        );

        assertEquals(
                OptionalInt.of(3),
                CyclomaticComplexityCalculator.calculate(constructor)
        );
    }

    @Test
    void excludesAbstractMethods() {
        MethodInfo method = createMethod(
                MemberKind.METHOD,
                Set.of(Modifier.ABSTRACT),
                0
        );

        assertEquals(
                OptionalInt.empty(),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    @Test
    void excludesNativeMethods() {
        MethodInfo method = createMethod(
                MemberKind.METHOD,
                Set.of(Modifier.NATIVE),
                0
        );

        assertEquals(
                OptionalInt.empty(),
                CyclomaticComplexityCalculator.calculate(method)
        );
    }

    private MethodInfo createMethod(
            MemberKind kind,
            Set<Modifier> modifiers,
            int decisionPoints
    ) {
        boolean constructor =
                kind == MemberKind.CONSTRUCTOR;

        return new MethodInfo(
                constructor
                        ? "Example#<init>()"
                        : "Example#run()",
                "Example",
                constructor ? "Example" : "run",
                kind,
                constructor
                        ? Optional.empty()
                        : Optional.of("void"),
                List.of(),
                modifiers,
                new SourceLocation(
                        Path.of("Example.java"),
                        1, 1, 3, 2
                ),
                decisionPoints
        );
    }
}