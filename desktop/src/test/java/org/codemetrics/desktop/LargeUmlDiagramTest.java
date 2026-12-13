
package org.codemetrics.desktop;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.TypeKind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ApplicationExtension.class)
class LargeUmlDiagramTest {

    private UmlDiagramView diagram;

    private List<ClassInfo> classes;

    @Start
    void start(Stage stage) {

        ClassInfo sample = SampleAnalysis.create()
                .getProject()
                .getClasses()
                .get(0);

        classes = IntStream.range(0, 85)
                .mapToObj(i -> new ClassInfo(
                        "example.Class" + i,
                        "example",
                        TypeKind.CLASS,
                        Set.of(),
                        Optional.empty(),
                        List.of(),
                        List.of(),
                        List.of(),
                        sample.getLocation()))
                .toList();

        diagram = new UmlDiagramView(classes);

        stage.setScene(
                new Scene(diagram, 900, 600));

        stage.show();
    }

    @Test
    void limitsRenderedClasses(FxRobot robot) {

        assertEquals(40, visibleNames(robot).size());

        assertEquals(
                "Page 1 of 3",
                pageLabel(robot).getText());

        assertTrue(previous(robot).isDisabled());

        assertFalse(next(robot).isDisabled());
    }

    @Test
    void allowsAccessToEveryPage(FxRobot robot) {

        assertEquals(
                "Class0",
                visibleNames(robot).get(0));

        robot.interact(() -> next(robot).fire());

        assertEquals(40, visibleNames(robot).size());

        assertEquals(
                "Class40",
                visibleNames(robot).get(0));

        robot.interact(() -> next(robot).fire());

        assertEquals(5, visibleNames(robot).size());

        assertEquals(
                "Class80",
                visibleNames(robot).get(0));

        assertTrue(next(robot).isDisabled());

        robot.interact(() -> previous(robot).fire());

        assertEquals(
                "Page 2 of 3",
                pageLabel(robot).getText());
    }

    @Test
    void resetsPaginationAfterFiltering(FxRobot robot) {

        robot.interact(() -> next(robot).fire());

        robot.interact(() ->
                diagram.setClasses(classes.subList(0, 10)));

        assertEquals(10, visibleNames(robot).size());

        assertEquals(
                "Page 1 of 1",
                pageLabel(robot).getText());

        assertTrue(next(robot).isDisabled());
        assertTrue(previous(robot).isDisabled());
    }

    @Test
    void navigatesToSelectedClass(FxRobot robot) {

        robot.interact(() ->
                diagram.selectClass("example.Class84"));

        assertEquals(
                "Page 3 of 3",
                pageLabel(robot).getText());

        assertTrue(
                visibleNames(robot).contains("Class84"));
    }

    @Test
    void handlesEmptyResults(FxRobot robot) {

        robot.interact(() ->
                diagram.setClasses(List.of()));

        assertTrue(visibleNames(robot).isEmpty());

        assertTrue(next(robot).isDisabled());

        assertTrue(previous(robot).isDisabled());
    }

    private List<String> visibleNames(FxRobot robot) {

        FlowPane container = robot
                .lookup("#umlClassContainer")
                .queryAs(FlowPane.class);

        return container.getChildren()
                .stream()
                .map(node ->
                        (Label) node.lookup("#umlClassName"))
                .map(Label::getText)
                .toList();
    }

    private Button next(FxRobot robot) {

        return robot.lookup("#nextUmlPage")
                .queryAs(Button.class);
    }

    private Button previous(FxRobot robot) {

        return robot.lookup("#previousUmlPage")
                .queryAs(Button.class);
    }

    private Label pageLabel(FxRobot robot) {

        return robot.lookup("#umlPageLabel")
                .queryAs(Label.class);
    }
}
