package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.codemetrics.model.*;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class ProjectExplorerViewTest {
    @Start
    void start(Stage stage) {
        ProjectExplorerView explorer = new ProjectExplorerView(
                SampleAnalysis.create().getProject());
        stage.setScene(new Scene(explorer, 350, 500));
        stage.show();
    }
    @Test
    void displaysAllClassesInitially(FxRobot robot) {
        assertEquals(3, visibleClasses(robot).size());
    }
    @Test
    void displaysAvailablePackages(FxRobot robot) {
        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();
        assertEquals(List.of("All packages", "model", "service"),
                selector.getItems());
    }
    @Test
    void filtersModelPackage(FxRobot robot) {
        selectPackage(robot, "model");
        assertEquals(List.of("model.Person", "model.Student"),
                visibleClasses(robot));
    }
    @Test
    void filtersServicePackage(FxRobot robot) {
        selectPackage(robot, "service");
        assertEquals(List.of("service.StudentService"),
                visibleClasses(robot));
    }
    @Test
    void restoresAllClasses(FxRobot robot) {
        selectPackage(robot, "model");
        selectPackage(robot, "All packages");
        assertEquals(3, visibleClasses(robot).size());
    }
    private void selectPackage(FxRobot robot, String name) {
        ComboBox<String> selector =
                robot.lookup("#packageSelector").queryComboBox();
        robot.interact(() ->
                selector.getSelectionModel().select(name));
    }
    private List<String> visibleClasses(FxRobot robot) {
        ListView<ClassInfo> list =
                robot.lookup("#classList").queryListView();
        return list.getItems().stream()
                .map(ClassInfo::getQualifiedName)
                .toList();
    }
    @Test
    void displaysAndFiltersDefaultPackage(FxRobot robot) {
        robot.interact(() -> {
            Path root = Path.of("sample-project");
            ClassInfo info = new ClassInfo("Standalone", "", TypeKind.CLASS, Set.of(Modifier.PUBLIC), Optional.empty(), List.of(), List.of(), List.of(), new SourceLocation(root.resolve("Standalone.java"), 1, 1, 2, 1));
            ProjectModel project = new ProjectModel(root, List.of(), List.of(info), List.of(), List.of(), List.of(), List.of());
            ProjectExplorerView explorer = new ProjectExplorerView(project);
            ComboBox<?> selector = (ComboBox<?>) explorer.lookup("#packageSelector");
            assertTrue(selector.getItems().contains("(default package)"));
            assertFalse(selector.getItems().contains(""));
            selector.getSelectionModel().select(1);
            ListView<?> classes = (ListView<?>) explorer.lookup("#classList");
            assertEquals(List.of(info), classes.getItems());
        });
    }
}
