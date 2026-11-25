package org.codemetrics.desktop;

import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import org.codemetrics.model.*;
import java.util.Set;
import java.util.stream.Collectors;

public class RelationshipView extends VBox {
    public RelationshipView(ProjectModel project) {
        Label title = new Label("Class relationships");
        title.getStyleClass().add("panel-title");

        Set<String> classNames = project.getClasses().stream()
                .map(ClassInfo::getQualifiedName)
                .collect(Collectors.toSet());

        ListView<String> relationships = new ListView<>();
        relationships.setId("relationshipList");

        relationships.getItems().setAll(
                project.getTypeReferences().stream()
                        .filter(ref -> classNames.contains(
                                ref.getSourceClassName()))
                        .filter(ref -> ref.getResolvedTargetName()
                                .filter(classNames::contains)
                                .isPresent())
                        .map(this::formatRelationship)
                        .distinct()
                        .toList());

        relationships.setPrefHeight(150);
        relationships.setPlaceholder(
                new Label("No class relationships"));

        setSpacing(12);
        getChildren().addAll(title, relationships);
    }

    private String formatRelationship(TypeReference reference) {
        String relation = switch (reference.getKind()) {
            case EXTENDS, INTERFACE_EXTENDS -> " extends ";
            case IMPLEMENTS -> " implements ";
            default -> " uses ";
        };

        return reference.getSourceClassName()
                + relation
                + reference.getResolvedTargetName().orElseThrow();
    }
}
