package org.codemetrics.analysis;

import java.util.OptionalInt;

import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;

final class CyclomaticComplexityCalculator {

    static OptionalInt calculate(MethodInfo method) {

        if (method.getModifiers().contains(Modifier.ABSTRACT)
                || method.getModifiers().contains(Modifier.NATIVE)) {
            return OptionalInt.empty();
        }

        return OptionalInt.of(
                1 + method.getDecisionPointCount()
        );
    }
}