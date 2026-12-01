package org.codemetrics.analysis;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

import com.sun.source.tree.MethodTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DecisionPointBoundaryTest {

    @Test
    void excludesDecisionsInsideLocalClasses()
            throws IOException {

        Map<String, Integer> counts = count("""
                class Example {
                    void outer(int x) {
                        if (x > 0) {
                            x++;
                        }

                        class Inner {
                            void inner(int y) {
                                if (y > 0) {
                                    y++;
                                }

                                while (y > 0) {
                                    y--;
                                }
                            }
                        }
                    }
                }
                """);

        assertEquals(
                Map.of("outer", 1, "inner", 2),
                counts
        );
    }

    @Test
    void excludesDecisionsInsideAnonymousClasses()
            throws IOException {

        Map<String, Integer> counts = count("""
                class Example {
                    void outer(int x) {
                        if (x > 0) {
                            x++;
                        }

                        Runnable task = new Runnable() {
                            public void run() {
                                if (true) {
                                    System.out.println("Run");
                                }
                            }
                        };
                    }
                }
                """);

        assertEquals(
                Map.of("outer", 1, "run", 1),
                counts
        );
    }

    @Test
    void countsDecisionsInsideConstructors()
            throws IOException {

        Map<String, Integer> counts = count("""
                class Example {
                    Example(int x) {
                        if (x > 0) {
                            x++;
                        }

                        while (x > 0) {
                            x--;
                        }
                    }
                }
                """);

        assertEquals(
                Map.of("<init>", 2),
                counts
        );
    }

    @Test
    void handlesMethodsWithoutBodies()
            throws IOException {

        Map<String, Integer> counts = count("""
                abstract class Example {
                    abstract void study();

                    native void execute();

                    void run() {}
                }
                """);

        assertEquals(
                Map.of("study", 0, "execute", 0, "run", 0),
                counts
        );
    }

    private Map<String, Integer> count(String source)
            throws IOException {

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

            Map<String, Integer> counts = new HashMap<>();

            TreeScanner<Void, Void> scanner =
                    new TreeScanner<>() {
                        @Override
                        public Void visitMethod(
                                MethodTree method,
                                Void unused
                        ) {
                            counts.put(
                                    method.getName().toString(),
                                    DecisionPointCounter.count(method)
                            );

                            return super.visitMethod(method, unused);
                        }
                    };

            task.parse().forEach(
                    unit -> scanner.scan(unit, null)
            );

            return counts;
        }
    }
}