package org.codemetrics.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ArgumentParserTest {
    @TempDir
    Path projectDir;
    @Test
    void rejectsMissingPath() {
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[]{}));
    }
    @Test
    void rejectsWrongPath() {
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[]{
                        projectDir.resolve("missing").toString()}));
    }
    @Test
    void acceptsValidPath() {
        assertEquals(projectDir,
                ArgumentParser.parse(new String[]{projectDir.toString()}));
    }
    @Test
    void rejectsBlankPath() {
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[]{" "}));
    }
    @Test
    void rejectsMultipleArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[]{"path1", "path2"}));
    }
    @Test
    void rejectsFileInsteadOfDirectory() throws java.io.IOException {
        Path file = java.nio.file.Files.createFile(projectDir.resolve("test.java"));
        assertThrows(IllegalArgumentException.class,
                () -> ArgumentParser.parse(new String[]{file.toString()}));
    }
}
