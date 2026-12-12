package org.codemetrics.desktop;

import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

public class ProjectExplorerView extends VBox {
    private final ProjectModel project;
    private final ComboBox<String> packageSelector;
    private final ListView<ClassInfo> classList;
    private final Label classCount;
    private final TextField search;
    private Consumer<List<ClassInfo>> onClassesChanged = classes -> {};
    private Consumer<ClassInfo> onClassSelected = info -> {};

    public ProjectExplorerView(ProjectModel project) {
        this.project = Objects.requireNonNull(project);
        Label title = new Label("Code navigator");
        title.getStyleClass().add("panel-title");
        Label packageLabel = new Label("PACKAGE FILTER");
        packageLabel.getStyleClass().add("eyebrow");
        packageSelector = new ComboBox<>();
        packageSelector.setId("packageSelector");
        packageSelector.getItems().add("All packages");
        packageSelector.getItems().addAll(PackageFilter.getPackages(project).stream()
                .map(UmlText::packageName).toList());
        packageSelector.getSelectionModel().selectFirst();
        packageSelector.setMaxWidth(Double.MAX_VALUE);
        packageSelector.setAccessibleText("Filter by package");

        search = new TextField();
        search.setId("classSearch");
        search.setPromptText("Find a class...");
        search.setAccessibleText("Search classes");

        classList = new ListView<>();
        classList.setId("classList");
        classList.setPlaceholder(new Label("No matching classes"));
        classList.setPrefHeight(126);
        classList.setMinHeight(82);
        classList.setCellFactory(list -> new ListCell<ClassInfo>() {
            @Override
            protected void updateItem(ClassInfo item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getQualifiedName());
                setTooltip(empty || item == null ? null : new Tooltip(item.getQualifiedName()));
            }
        });
        classCount = new Label();
        classCount.getStyleClass().add("section-description");
        packageSelector.setOnAction(event -> refreshClasses());
        search.textProperty().addListener((observable, previous, current) -> refreshClasses());
        classList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> onClassSelected.accept(current));
        setSpacing(8);
        setPrefWidth(240);
        getStyleClass().add("explorer-panel");
        VBox.setVgrow(classList, Priority.ALWAYS);
        getChildren().addAll(title, packageLabel, packageSelector, search, classList, classCount);
        refreshClasses();
    }

    public void setOnClassesChanged(Consumer<List<ClassInfo>> listener) {
        onClassesChanged = Objects.requireNonNull(listener);
        listener.accept(List.copyOf(classList.getItems()));
    }

    public void setOnClassSelected(Consumer<ClassInfo> listener) {
        onClassSelected = Objects.requireNonNull(listener);
        listener.accept(classList.getSelectionModel().getSelectedItem());
    }

    public void selectClass(String qualifiedName) {
        for (ClassInfo info : classList.getItems()) {
            if (info.getQualifiedName().equals(qualifiedName)) {
                classList.getSelectionModel().select(info);
                classList.scrollTo(info);
                return;
            }
        }
    }

    public String getSelectedPackageFilter() {
        String selected = packageSelector.getValue();
        if ("All packages".equals(selected)) return null;
        if ("(default package)".equals(selected)) return "";
        return selected;
    }

    private void refreshClasses() {
        ClassInfo previous = classList.getSelectionModel().getSelectedItem();
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        List<ClassInfo> visible = PackageFilter.filter(project, getSelectedPackageFilter()).stream()
                .filter(info -> info.getQualifiedName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
        classList.getItems().setAll(visible);
        classCount.setText(visible.size() + " classes visible");
        onClassesChanged.accept(List.copyOf(visible));
        if (previous != null && visible.contains(previous)) {
            classList.getSelectionModel().select(previous);
        } else if (!visible.isEmpty()) {
            classList.getSelectionModel().selectFirst();
        } else {
            classList.getSelectionModel().clearSelection();
        }
        onClassSelected.accept(classList.getSelectionModel().getSelectedItem());
    }
}
