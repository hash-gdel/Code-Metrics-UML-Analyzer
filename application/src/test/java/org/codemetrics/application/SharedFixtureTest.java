package org.codemetrics.application;

import org.codemetrics.fixtures.SampleProjectFactory;
import org.codemetrics.model.ProjectModel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class SharedFixtureTest {

    @Test
    void sharedFixtureIsAccessible() {
        ProjectModel project = SampleProjectFactory.create();

        assertEquals(3, project.getClasses().size());
    }
}