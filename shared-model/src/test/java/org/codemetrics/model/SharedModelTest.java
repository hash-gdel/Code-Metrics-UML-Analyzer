package org.codemetrics.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class SharedModelTest {

    @Test
    void projectModelCopiesInputLists() {
        SourceLocation location
                = new SourceLocation(Path.of("Student.java"), 1, 1, 5, 1);

        ClassInfo student = new ClassInfo(
                "school.Student",
                "school",
                TypeKind.CLASS,
                Set.of(Modifier.PUBLIC),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                location
        );

        List<ClassInfo> classes = new ArrayList<>();
        classes.add(student);

        ProjectModel project = new ProjectModel(
                Path.of("school-project"),
                List.of(),
                classes,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );

        classes.clear();

        assertEquals(1, project.getClasses().size());
        assertEquals(
                "school.Student",
                project.getClasses().get(0).getQualifiedName()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> project.getClasses().clear()
        );
    }

    @Test
    void methodInfoCopiesItsParameters() {
        SourceLocation location
                = new SourceLocation(Path.of("Student.java"), 3, 1, 5, 1);

        List<ParameterInfo> parameters = new ArrayList<>();
        parameters.add(new ParameterInfo("name", "String"));

        MethodInfo method = new MethodInfo(
                "school.Student#setName(java.lang.String)",
                "school.Student",
                "setName",
                MemberKind.METHOD,
                Optional.of("void"),
                parameters,
                Set.of(Modifier.PUBLIC),
                location,
                0
        );

        parameters.clear();

        assertEquals(1, method.getParameters().size());
        assertEquals(0, method.getDecisionPointCount());

        assertThrows(
                UnsupportedOperationException.class,
                () -> method.getParameters().clear()
        );
    }

    @Test
    void unknownMetricIsNotReportedAsZero() {
        MetricValue metric = new MetricValue(
                MetricKind.DIT,
                "school.Student",
                null,
                false
        );

        assertFalse(metric.isComplete());
        assertTrue(metric.getValue().isEmpty());
    }

    @Test
    void completeMetricMustHaveAValue() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new MetricValue(
                        MetricKind.CC,
                        "school.Student#getName()",
                        null,
                        true
                )
        );
    }

    @Test
    void sourceFileCodeLinesAreImmutable() {
        Set<Integer> lines = new HashSet<>(Set.of(1, 2, 4));

        SourceFileInfo file = new SourceFileInfo(
                Path.of("Student.java"),
                "school",
                lines
        );

        lines.clear();

        assertEquals(3, file.getCodeLines().size());

        assertThrows(
                UnsupportedOperationException.class,
                () -> file.getCodeLines().add(10)
        );
    }

    @Test
    void packageCyclesAreDefensivelyCopied() {
        List<String> cycle = new ArrayList<>(
                List.of("ui", "database")
        );

        QualityReport report = new QualityReport(
                List.of(),
                List.of(cycle),
                List.of()
        );

        cycle.clear();

        assertEquals(
                2,
                report.getPackageCycles().get(0).size()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> report.getPackageCycles().get(0).add("service")
        );
    }

    @Test
    void invalidSourceLocationIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SourceLocation(
                        Path.of("Student.java"),
                        5, 1, 3, 1
                )
        );
    }

    @Test
    void memberReferenceCanOriginateFromFieldInitializer() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 4, 27, 4, 40
        );

        MemberReference reference = new MemberReference(
                "school.Student",
                "school.Student#name",
                MemberReferenceOrigin.FIELD_INITIALIZER,
                Optional.of("school.Student#defaultName()"),
                Optional.of("school.Student"),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        assertEquals(
                "school.Student",
                reference.getSourceClassName()
        );

        assertEquals(
                "school.Student#name",
                reference.getSourceElementId()
        );

        assertEquals(
                MemberReferenceOrigin.FIELD_INITIALIZER,
                reference.getOrigin()
        );

        assertEquals(
                "school.Student#defaultName()",
                reference.getTargetMemberId().orElseThrow()
        );
    }

    @Test
    void sourceLocationSupportsExclusiveEndPosition() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 1, 1, 1, 7
        );

        assertEquals(1, location.getStartLine());
        assertEquals(1, location.getStartColumn());
        assertEquals(1, location.getEndLine());
        assertEquals(7, location.getEndColumn());
    }

    @Test
    void sourceLocationSupportsMultilineRanges() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 2, 10, 5, 1
        );

        assertEquals(2, location.getStartLine());
        assertEquals(10, location.getStartColumn());
        assertEquals(5, location.getEndLine());
        assertEquals(1, location.getEndColumn());
    }

    @Test
    void sourceLocationSupportsEmptyRanges() {
        assertDoesNotThrow(() -> new SourceLocation(
                Path.of("Student.java"), 3, 5, 3, 5
        ));
    }

    @Test
    void sourceLocationRejectsReversedColumns() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SourceLocation(
                        Path.of("Student.java"), 3, 10, 3, 5
                )
        );
    }

    @Test
    void unresolvedTypeReferencePreservesOriginalName() {
        SourceLocation location = new SourceLocation(
                Path.of("Payment.java"), 3, 13, 3, 28
        );

        TypeReference reference = new TypeReference(
                "finance.Payment",
                "ExternalService",
                Optional.empty(),
                TypeReferenceKind.FIELD_TYPE,
                location
        );

        assertEquals(
                "ExternalService",
                reference.getReferencedTypeName()
        );

        assertTrue(reference.getResolvedTargetName().isEmpty());
    }

    @Test
    void memberReferenceCanBePartiallyResolved() {
        SourceLocation location = new SourceLocation(
                Path.of("Payment.java"), 5, 9, 5, 26
        );

        MemberReference reference = new MemberReference(
                "finance.Payment",
                "finance.Payment#process()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.of("finance.PaymentService"),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        assertTrue(reference.getTargetMemberId().isEmpty());

        assertEquals(
                "finance.PaymentService",
                reference.getTargetOwnerClassName().orElseThrow()
        );
    }

    @Test
    void memberReferenceCanBeUnresolved() {
        SourceLocation location = new SourceLocation(
                Path.of("Payment.java"), 5, 9, 5, 26
        );

        MemberReference reference = new MemberReference(
                "finance.Payment",
                "finance.Payment#process()",
                MemberReferenceOrigin.METHOD,
                Optional.empty(),
                Optional.empty(),
                MemberReferenceKind.METHOD_CALL,
                location
        );

        assertTrue(reference.getTargetMemberId().isEmpty());
        assertTrue(reference.getTargetOwnerClassName().isEmpty());
    }

    @Test
    void diagnosticCanHaveMissingSourceLocation() {
        AnalysisDiagnostic diagnostic = new AnalysisDiagnostic(
                "MISSING_SOURCE_POSITION",
                DiagnosticSeverity.WARNING,
                "Source position could not be determined",
                Optional.empty(),
                Optional.of("finance.Payment")
        );

        assertEquals(
                "MISSING_SOURCE_POSITION",
                diagnostic.getCode()
        );

        assertEquals(
                DiagnosticSeverity.WARNING,
                diagnostic.getSeverity()
        );

        assertTrue(diagnostic.getLocation().isEmpty());

        assertEquals(
                "finance.Payment",
                diagnostic.getAffectedElementId().orElseThrow()
        );
    }

    @Test
    void incompleteMetricCanHaveProvisionalValue() {
        MetricValue metric = new MetricValue(
                MetricKind.CBO,
                "finance.Payment",
                2,
                false
        );

        assertFalse(metric.isComplete());
        assertEquals(2, metric.getValue().orElseThrow());
    }

    @Test
    void classInfoCopiesItsCollections() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 1, 1, 10, 2
        );

        Set<Modifier> modifiers = new HashSet<>(
                Set.of(Modifier.PUBLIC)
        );

        List<String> interfaces = new ArrayList<>(
                List.of("school.Learner")
        );

        List<FieldInfo> fields = new ArrayList<>();
        fields.add(new FieldInfo(
                "school.Student#name",
                "school.Student",
                "name",
                "java.lang.String",
                Set.of(Modifier.PRIVATE),
                location
        ));

        List<MethodInfo> methods = new ArrayList<>();
        methods.add(new MethodInfo(
                "school.Student#getName()",
                "school.Student",
                "getName",
                MemberKind.METHOD,
                Optional.of("java.lang.String"),
                List.of(),
                Set.of(Modifier.PUBLIC),
                location,
                0
        ));

        ClassInfo student = new ClassInfo(
                "school.Student",
                "school",
                TypeKind.CLASS,
                modifiers,
                Optional.empty(),
                interfaces,
                fields,
                methods,
                location
        );

        modifiers.clear();
        interfaces.clear();
        fields.clear();
        methods.clear();

        assertEquals(1, student.getModifiers().size());
        assertEquals(1, student.getInterfaceNames().size());
        assertEquals(1, student.getFields().size());
        assertEquals(1, student.getMethods().size());

        assertThrows(
                UnsupportedOperationException.class,
                () -> student.getModifiers().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> student.getInterfaceNames().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> student.getFields().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> student.getMethods().clear()
        );
    }

    @Test
    void fieldInfoCopiesItsModifiers() {
        Set<Modifier> modifiers = new HashSet<>(
                Set.of(Modifier.PRIVATE)
        );

        FieldInfo field = new FieldInfo(
                "school.Student#name",
                "school.Student",
                "name",
                "java.lang.String",
                modifiers,
                new SourceLocation(
                        Path.of("Student.java"), 3, 5, 3, 25
                )
        );

        modifiers.clear();

        assertEquals(
                Set.of(Modifier.PRIVATE),
                field.getModifiers()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> field.getModifiers().add(Modifier.STATIC)
        );
    }

    @Test
    void methodInfoRejectsNegativeDecisionCount() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 3, 1, 5, 2
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new MethodInfo(
                        "school.Student#getName()",
                        "school.Student",
                        "getName",
                        MemberKind.METHOD,
                        Optional.of("java.lang.String"),
                        List.of(),
                        Set.of(Modifier.PUBLIC),
                        location,
                        -1
                )
        );
    }

    @Test
    void constructorCannotHaveReturnType() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 3, 1, 5, 2
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new MethodInfo(
                        "school.Student#<init>()",
                        "school.Student",
                        "Student",
                        MemberKind.CONSTRUCTOR,
                        Optional.of("void"),
                        List.of(),
                        Set.of(Modifier.PUBLIC),
                        location,
                        0
                )
        );
    }

    @Test
    void overloadedMethodsHaveDistinctIdentifiers() {
        SourceLocation location = new SourceLocation(
                Path.of("Student.java"), 3, 1, 5, 2
        );

        MethodInfo first = new MethodInfo(
                "school.Student#setGrade(int)",
                "school.Student",
                "setGrade",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(new ParameterInfo("grade", "int")),
                Set.of(Modifier.PUBLIC),
                location,
                0
        );

        MethodInfo second = new MethodInfo(
                "school.Student#setGrade(double)",
                "school.Student",
                "setGrade",
                MemberKind.METHOD,
                Optional.of("void"),
                List.of(new ParameterInfo("grade", "double")),
                Set.of(Modifier.PUBLIC),
                location,
                0
        );

        assertEquals(first.getName(), second.getName());
        assertNotEquals(first.getId(), second.getId());

        assertEquals(
                "school.Student#setGrade(int)",
                first.getId()
        );

        assertEquals(
                "school.Student#setGrade(double)",
                second.getId()
        );
    }

    @Test
    void completeMetricCanHaveZeroValue() {
        MetricValue metric = new MetricValue(
                MetricKind.NOC,
                "school.Student",
                0,
                true
        );

        assertTrue(metric.isComplete());
        assertTrue(metric.getValue().isPresent());
        assertEquals(0, metric.getValue().orElseThrow());
    }
}
