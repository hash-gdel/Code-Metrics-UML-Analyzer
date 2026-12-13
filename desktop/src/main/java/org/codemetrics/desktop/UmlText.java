package org.codemetrics.desktop;

import org.codemetrics.model.*;
import java.util.Set;
import java.util.stream.Collectors;

final class UmlText {
    private UmlText() { }

    static String simpleName(String name) {
        return name.replaceAll("(?:[a-zA-Z_$][a-zA-Z0-9_$]*\\.)+", "");
    }

    static String packageName(String name) {
        return name.isEmpty() ? "(default package)" : name;
    }

    static String field(FieldInfo field) {
        return visibility(field.getModifiers()) + " " + field.getName()
                + " : " + simpleName(field.getTypeName());
    }

    static String method(MethodInfo method) {
        String parameters = method.getParameters().stream()
                .map(p -> p.getName() + " : " + simpleName(p.getTypeName()))
                .collect(Collectors.joining(", "));
        return visibility(method.getModifiers()) + " " + method.getName()
                + "(" + parameters + ")" + method.getReturnTypeName()
                .map(type -> " : " + simpleName(type)).orElse("");
    }

    static String relation(TypeReference reference) {
        return switch (reference.getKind()) {
            case EXTENDS, INTERFACE_EXTENDS -> "extends";
            case IMPLEMENTS -> "implements";
            default -> "uses";
        };
    }

    private static String visibility(Set<Modifier> modifiers) {
        if (modifiers.contains(Modifier.PUBLIC)) return "+";
        if (modifiers.contains(Modifier.PRIVATE)) return "-";
        if (modifiers.contains(Modifier.PROTECTED)) return "#";
        return "~";
    }
}
