package org.codemetrics.analysis;

import java.io.IOException;
import java.net.URI;
import java.util.List;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.JavacTask;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DecisionPointCounterTest {

    @Test
    void countsStraightLineMethod() throws IOException {
        assertEquals(0, count("""
                int x = 1;
                x++;
                """));
    }

    @Test
    void countsOneIfStatement() throws IOException {
        assertEquals(1, count("""
                if (n > 0) {
                    n++;
                }
                """));
    }

    @Test
    void countsTwoIfStatements() throws IOException {
        assertEquals(2, count("""
                if (n > 0) {
                    n++;
                }

                if (n < 10) {
                    n--;
                }
                """));
    }

    @Test
    void doesNotCountElseSeparately() throws IOException {
        assertEquals(1, count("""
                if (n > 0) {
                    n++;
                } else {
                    n--;
                }
                """));
    }

    @Test
    void countsForLoop() throws IOException {
        assertEquals(1, count("""
                for (int i = 0; i < n; i++) {
                    System.out.println(i);
                }
                """));
    }

    @Test
    void countsEnhancedForLoop() throws IOException {
        assertEquals(1, count("""
                for (int value : values) {
                    System.out.println(value);
                }
                """));
    }

    @Test
    void countsWhileLoop() throws IOException {
        assertEquals(1, count("""
                while (n > 0) {
                    n--;
                }
                """));
    }

    @Test
    void countsDoWhileLoop() throws IOException {
        assertEquals(1, count("""
                do {
                    n--;
                } while (n > 0);
                """));
    }

    @Test
    void countsNestedDecisions() throws IOException {
        assertEquals(2, count("""
                if (n > 0) {
                    while (n > 0) {
                        n--;
                    }
                }
                """));
    }

    private int count(String body) throws IOException {
        String source = """
                class Example {
                    void run(int n, int[] values) {
                """ + body + """
                    }
                }
                """;

        JavaFileObject file = new SimpleJavaFileObject(
                URI.create("string:///Example.java"),
                JavaFileObject.Kind.SOURCE
        ) {
            @Override
            public CharSequence getCharContent(
                    boolean ignoreEncodingErrors
            ) {
                return source;
            }
        };

        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);

        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(
                             null, null, null
                     )) {

            fileManager.setLocationFromPaths(
                    StandardLocation.CLASS_PATH,
                    List.of()
            );

            fileManager.setLocationFromPaths(
                    StandardLocation.ANNOTATION_PROCESSOR_PATH,
                    List.of()
            );

            JavacTask task = (JavacTask) compiler.getTask(
                    null,
                    fileManager,
                    null,
                    List.of("--release", "17", "-proc:none"),
                    null,
                    List.of(file)
            );

            CompilationUnitTree unit =
                    task.parse().iterator().next();

            ClassTree classTree =
                    (ClassTree) unit.getTypeDecls().get(0);

            MethodTree method = classTree.getMembers().stream()
                    .filter(member -> member instanceof MethodTree)
                    .map(member -> (MethodTree) member)
                    .filter(member -> member.getName()
                            .contentEquals("run"))
                    .findFirst()
                    .orElseThrow();

            return DecisionPointCounter.count(method);
        }
    }
}