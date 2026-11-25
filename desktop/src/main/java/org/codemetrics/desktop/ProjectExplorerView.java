package org.codemetrics.desktop;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.ProjectModel;
import java.util.List;
import java.util.function.Consumer;

public class ProjectExplorerView extends VBox {
    private final ProjectModel project;
    private final ComboBox<String> packageSelector;
    private final ListView<ClassInfo> classList;
    private final Label classCount;
    private Consumer<List<ClassInfo>> onClassesChanged = classes -> {};

    public ProjectExplorerView(ProjectModel project) {
        this.project = project;

        Label title = new Label("Project explorer");
        title.getStyleClass().add("panel-title");

        Label packageLabel = new Label("Package");
        packageLabel.getStyleClass().add("section-description");

        packageSelector = new ComboBox<>();
        packageSelector.setId("packageSelector");
        packageSelector.getItems().add("All packages");
        packageSelector.getItems().addAll(
                PackageFilter.getPackages(project).stream()
                        .map(name -> name.isEmpty() ? "(default package)" : name)
                        .toList());
        packageSelector.getSelectionModel().selectFirst();
        packageSelector.setMaxWidth(Double.MAX_VALUE);

        classList = new ListView<>();
        classList.setId("classList");
        classList.setCellFactory(list -> new ListCell<ClassInfo>() {
            @Override
            protected void updateItem(ClassInfo item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null
                        ? null : item.getQualifiedName());
            }
        });

        classCount = new Label();
        classCount.getStyleClass().add("section-description");

        packageSelector.setOnAction(event -> refreshClasses());

        setSpacing(12);
        setPrefWidth(260);
        getStyleClass().add("explorer-panel");

        VBox.setVgrow(classList, Priority.ALWAYS);
        getChildren().addAll(title, packageLabel,
                packageSelector, classList, classCount);

        refreshClasses();
    }

    public void setOnClassesChanged(Consumer<List<ClassInfo>> listener) {
        this.onClassesChanged = listener;
        listener.accept(List.copyOf(classList.getItems()));
    }

    private void refreshClasses() {
        String selected = packageSelector.getValue();
        String filter = "All packages".equals(selected)
                ? null : "(default package)".equals(selected) ? "" : selected;

        classList.getItems().setAll(
                PackageFilter.filter(project, filter));

        classCount.setText(classList.getItems().size()
                + " classes visible");

        onClassesChanged.accept(List.copyOf(classList.getItems()));
    }
}

