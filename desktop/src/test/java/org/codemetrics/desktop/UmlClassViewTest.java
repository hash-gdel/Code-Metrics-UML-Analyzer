package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.codemetrics.model.ClassInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class UmlClassViewTest {
    private Stage stage;

    @Start
    void start(Stage stage) {
        this.stage = stage;
        stage.setScene(new Scene(
                new UmlClassView(findClass("model.Person")),
                400, 300));
        stage.show();
    }
    @Test
    void displaysClassName(FxRobot robot) {
        assertEquals("Person", text(robot, "#umlClassName"));
    }
    @Test
    void displaysPackageName(FxRobot robot) {
        assertEquals("model", text(robot, "#umlPackage"));
    }
    @Test
    void displaysField(FxRobot robot) {
        assertTrue(text(robot, "#umlFields")
                .contains("- name : String"));
    }
    @Test
    void displaysMethod(FxRobot robot) {
        assertTrue(text(robot, "#umlMethods")
                .contains("+ getName() : String"));
    }
    @Test
    void displaysMethodParameters(FxRobot robot) {
        robot.interact(() -> stage.getScene().setRoot(
                new UmlClassView(findClass("service.StudentService"))));
        assertTrue(text(robot, "#umlMethods")
                .contains("+ evaluate(student : Student) : boolean"));
    }
    @Test
    void handlesClassWithoutFields(FxRobot robot) {
        robot.interact(() -> stage.getScene().setRoot(
                new UmlClassView(findClass("service.StudentService"))));
        assertEquals("", text(robot, "#umlFields"));
    }
    private ClassInfo findClass(String name) {
        return SampleAnalysis.create().getProject()
                .getClasses().stream()
                .filter(c -> c.getQualifiedName().equals(name))
                .findFirst().orElseThrow();
    }
    private String text(FxRobot robot, String id) {
        return robot.lookup(id).queryAs(Label.class).getText();
    }
}
