package org.codemetrics.analysis;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.codemetrics.api.PlantUmlExporter;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.TypeKind;
import org.codemetrics.model.TypeReference;
import org.codemetrics.model.TypeReferenceKind;

public final class JavaPlantUmlExporter
        implements PlantUmlExporter {

    @Override
    public String export(
            ProjectModel project,
            String packageFilter
    ) {
        StringBuilder result = new StringBuilder();

        result.append("@startuml\n");

        List<ClassInfo> classes = project.getClasses()
            .stream()
            .filter(classInfo ->
                    packageFilter == null
                    || classInfo.getPackageName()
                            .equals(packageFilter)
            )
            .sorted(Comparator.comparing(
                    ClassInfo::getQualifiedName
            ))
            .toList();

        Map<String, String> aliases = new HashMap<>();

        for (int i = 0; i < classes.size(); i++) {
            ClassInfo classInfo = classes.get(i);

            String alias = "C" + i;

            aliases.put(
                    classInfo.getQualifiedName(),
                    alias
            );

            appendClass(result, classInfo, alias);
        }

        appendInheritanceRelationships(
                result,
                project,
                aliases
        );

        appendAssociations(
                result,
                project,
                aliases
        );

        result.append("@enduml\n");

        return result.toString();
    }

    private void appendClass(
            StringBuilder result,
            ClassInfo classInfo,
            String alias
    ) {
        result.append(declarationKeyword(classInfo))
                .append(" \"")
                .append(displayName(classInfo.getQualifiedName()))
                .append("\" as ")
                .append(alias);

        if (classInfo.getKind() == TypeKind.RECORD) {
            result.append(" <<record>>");
        }

        result.append(" {\n");

        classInfo.getFields().stream()
                .sorted(Comparator.comparing(FieldInfo::getId))
                .forEach(field -> appendField(result, field));

        classInfo.getMethods().stream()
                .sorted(Comparator.comparing(MethodInfo::getId))
                .forEach(method -> appendMethod(result, method));

        result.append("}\n");
    }

    private void appendField(
            StringBuilder result,
            FieldInfo field
    ) {
        String type = singleLine(field.getTypeName());

        result.append("    ");

        if (type.contains("(") || type.contains(")")) {
            result.append("{field} ");
        }

        result.append(memberModifiers(field.getModifiers()))
                .append(visibility(field.getModifiers()))
                .append(" ")
                .append(field.getName())
                .append(" : ")
                .append(type)
                .append("\n");
    }

    private void appendMethod(
            StringBuilder result,
            MethodInfo method
    ) {
        String parameters = method.getParameters().stream()
                .map(parameter ->
                        parameter.getName()
                        + " : "
                        + singleLine(parameter.getTypeName())
                )
                .collect(Collectors.joining(", "));

        result.append("    ")
                .append(memberModifiers(method.getModifiers()))
                .append(visibility(method.getModifiers()))
                .append(" ")
                .append(method.getName())
                .append("(")
                .append(parameters)
                .append(")");

        method.getReturnTypeName().ifPresent(
                returnType -> result.append(" : ")
                        .append(singleLine(returnType))
        );

        result.append("\n");
    }

    private void appendInheritanceRelationships(
            StringBuilder result,
            ProjectModel project,
            Map<String, String> aliases
    ) {
        Set<String> relationships = new TreeSet<>();

        for (TypeReference reference
                : project.getTypeReferences()) {

            String arrow = switch (reference.getKind()) {
                case EXTENDS, INTERFACE_EXTENDS -> "<|--";
                case IMPLEMENTS -> "<|..";
                default -> null;
            };

            if (arrow == null) {
                continue;
            }

            String sourceAlias = aliases.get(
                    reference.getSourceClassName()
            );

            String targetAlias = reference
                    .getResolvedTargetName()
                    .map(aliases::get)
                    .orElse(null);

            if (sourceAlias == null || targetAlias == null) {
                continue;
            }

            if (sourceAlias.equals(targetAlias)) {
                continue;
            }

            relationships.add(
                    targetAlias
                    + " "
                    + arrow
                    + " "
                    + sourceAlias
            );
        }

        for (String relationship : relationships) {
            result.append(relationship).append("\n");
        }
    }

    private void appendAssociations(
            StringBuilder result,
            ProjectModel project,
            Map<String, String> aliases
    ) {
        Set<String> associations = new TreeSet<>();

        for (TypeReference reference
                : project.getTypeReferences()) {

            if (reference.getKind()
                    != TypeReferenceKind.FIELD_TYPE) {
                continue;
            }

            String sourceAlias = aliases.get(
                    reference.getSourceClassName()
            );

            String targetAlias = reference
                    .getResolvedTargetName()
                    .map(aliases::get)
                    .orElse(null);

            if (sourceAlias == null || targetAlias == null) {
                continue;
            }

            if (sourceAlias.equals(targetAlias)) {
                continue;
            }

            associations.add(
                    sourceAlias + " --> " + targetAlias
            );
        }

        for (String association : associations) {
            result.append(association).append("\n");
        }
    }

    private String singleLine(String value) {
        return value.replaceAll("[\\r\\n\\t]+", " ");
    }

    private String displayName(String value) {
        return singleLine(value)
                .replace("\"", "<U+0022>");
    }

    private String visibility(Set<Modifier> modifiers) {

        if (modifiers.contains(Modifier.PUBLIC)) {
            return "+";
        }

        if (modifiers.contains(Modifier.PRIVATE)) {
            return "-";
        }

        if (modifiers.contains(Modifier.PROTECTED)) {
            return "#";
        }

        return "~";
    }

    private String memberModifiers(
            Set<Modifier> modifiers
    ) {
        StringBuilder result = new StringBuilder();

        if (modifiers.contains(Modifier.STATIC)) {
            result.append("{static} ");
        }

        if (modifiers.contains(Modifier.ABSTRACT)) {
            result.append("{abstract} ");
        }

        return result.toString();
    }

    private String declarationKeyword(
            ClassInfo classInfo
    ) {
        return switch (classInfo.getKind()) {
            case INTERFACE -> "interface";
            case ENUM -> "enum";
            case ANNOTATION -> "annotation";
            case RECORD -> "class";

            case CLASS -> classInfo.getModifiers()
                    .contains(Modifier.ABSTRACT)
                    ? "abstract class"
                    : "class";
        };
    }
}