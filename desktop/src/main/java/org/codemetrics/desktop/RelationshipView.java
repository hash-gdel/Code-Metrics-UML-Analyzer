package org.codemetrics.desktop;

import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import org.codemetrics.model.*;

import java.util.Set;
import java.util.List;
import java.util.stream.Collectors;

public class RelationshipView extends VBox {

    private final ProjectModel project;
    private final ListView<String> relationships =
            new ListView<>();

    public RelationshipView(ProjectModel project) {
        this.project = project;

        Label title = new Label("Class relationships");
        title.getStyleClass().add("panel-title");

        relationships.setId("relationshipList");

        relationships.setCellFactory(list -> new ListCell<String>() {

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);

                setText(null);
                setGraphic(null);
                setAccessibleText(empty ? null : item);

                if (empty || item == null) {
                    return;
                }

                String[] parts = item.split(" ", 3);

                if (parts.length != 3) {
                    setText(item);
                    return;
                }

                Text source = new Text(parts[0]);
                source.setStyle(
                        "-fx-font-weight: bold; "
                        + "-fx-fill: #142429;");

                Text relation = new Text(
                        "   " + parts[1] + "   ");

                String color = "uses".equals(parts[1])
                        ? "#925B2C"
                        : "#37674D";

                relation.setStyle(
                        "-fx-font-weight: bold; "
                        + "-fx-fill: " + color + ";");

                Text target = new Text(parts[2]);
                target.setStyle(
                        "-fx-font-weight: bold; "
                        + "-fx-fill: #142429;");

                TextFlow flow = new TextFlow(
                        source, relation, target);

                setGraphic(flow);
            }
        });

        setClasses(project.getClasses());

        relationships.setPrefHeight(150);

        relationships.setPlaceholder(
                new Label("No class relationships"));

        setSpacing(12);

        getChildren().addAll(title, relationships);
    }

    public void setClasses(List<ClassInfo> classes) {
        Set<String> classNames = classes.stream()
                .map(ClassInfo::getQualifiedName)
                .collect(Collectors.toSet());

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
