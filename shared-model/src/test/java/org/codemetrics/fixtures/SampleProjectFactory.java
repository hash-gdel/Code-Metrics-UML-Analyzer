package org.codemetrics.fixtures;

import org.codemetrics.model.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class SampleProjectFactory {

    private SampleProjectFactory() {
    }

    public static ProjectModel create() {

        Path root = Path.of("sample-project");
        Path personPath = root.resolve("model/Person.java");
        Path studentPath = root.resolve("model/Student.java");
        Path servicePath = root.resolve("service/StudentService.java");

        SourceFileInfo personFile = new SourceFileInfo(
                personPath,
                "model",
                Set.of(1, 3, 4, 6, 7, 8, 9)
        );

        SourceFileInfo studentFile = new SourceFileInfo(
                studentPath,
                "model",
                Set.of(1, 3, 4, 6, 7, 8, 9)
        );

        SourceFileInfo serviceFile = new SourceFileInfo(
                servicePath,
                "service",
                Set.of(1, 3, 5, 6, 7, 8, 9, 10, 11)
        );

        FieldInfo nameField = new FieldInfo(
                "model.Person#name",
                "model.Person",
                "name",
                "java.lang.String",
                Set.of(Modifier.PRIVATE),
                new SourceLocation(personPath, 4, 5, 4, 25)
        );

        MethodInfo getName = new MethodInfo(
                "model.Person#getName()",
                "model.Person",
                "getName",
                MemberKind.METHOD,
                Optional.of("java.lang.String"),
                List.of(),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(personPath, 6, 5, 8, 6),
                0
        );

        ClassInfo person = new ClassInfo(
                "model.Person",
                "model",
                TypeKind.CLASS,
                Set.of(Modifier.PUBLIC),
                Optional.empty(),
                List.of(),
                List.of(nameField),
                List.of(getName),
                new SourceLocation(personPath, 3, 1, 9, 2)
        );

        FieldInfo gradeField = new FieldInfo(
                "model.Student#grade",
                "model.Student",
                "grade",
                "int",
                Set.of(Modifier.PRIVATE),
                new SourceLocation(studentPath, 4, 5, 4, 23)
        );

        MethodInfo isPassing = new MethodInfo(
                "model.Student#isPassing()",
                "model.Student",
                "isPassing",
                MemberKind.METHOD,
                Optional.of("boolean"),
                List.of(),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(studentPath, 6, 5, 8, 6),
                0
        );

        ClassInfo student = new ClassInfo(
                "model.Student",
                "model",
                TypeKind.CLASS,
                Set.of(Modifier.PUBLIC),
                Optional.of("model.Person"),
                List.of(),
                List.of(gradeField),
                List.of(isPassing),
                new SourceLocation(studentPath, 3, 1, 9, 2)
        );

        MethodInfo evaluate = new MethodInfo(
                "service.StudentService#evaluate(model.Student)",
                "service.StudentService",
                "evaluate",
                MemberKind.METHOD,
                Optional.of("boolean"),
                List.of(
                        new ParameterInfo(
                                "student",
                                "model.Student"
                        )
                ),
                Set.of(Modifier.PUBLIC),
                new SourceLocation(servicePath, 6, 5, 10, 6),
                1
        );

        ClassInfo service = new ClassInfo(
                "service.StudentService",
                "service",
                TypeKind.CLASS,
                Set.of(Modifier.PUBLIC),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(evaluate),
                new SourceLocation(servicePath, 5, 1, 11, 2)
        );

        TypeReference inheritance = new TypeReference(
                "model.Student",
                "Person",
                Optional.of("model.Person"),
                TypeReferenceKind.EXTENDS,
                new SourceLocation(studentPath, 3, 30, 3, 36)
        );

        TypeReference parameterReference = new TypeReference(
                "service.StudentService",
                "Student",
                Optional.of("model.Student"),
                TypeReferenceKind.PARAMETER_TYPE,
                new SourceLocation(servicePath, 6, 29, 6, 36)
        );

        TypeReference nameFieldType = new TypeReference(
                "model.Person",
                "String",
                Optional.of("java.lang.String"),
                TypeReferenceKind.FIELD_TYPE,
                new SourceLocation(personPath, 4, 13, 4, 19)
        );

        TypeReference getNameReturnType = new TypeReference(
                "model.Person",
                "String",
                Optional.of("java.lang.String"),
                TypeReferenceKind.RETURN_TYPE,
                new SourceLocation(personPath, 6, 12, 6, 18)
        );

        MemberReference nameAccess = new MemberReference(
                "model.Person",
                "model.Person#getName()",
                MemberReferenceOrigin.METHOD,
                Optional.of("model.Person#name"),
                Optional.of("model.Person"),
                MemberReferenceKind.FIELD_ACCESS,
                new SourceLocation(personPath, 7, 16, 7, 20)
        );

        MemberReference gradeAccess = new MemberReference(
                "model.Student",
                "model.Student#isPassing()",
                MemberReferenceOrigin.METHOD,
                Optional.of("model.Student#grade"),
                Optional.of("model.Student"),
                MemberReferenceKind.FIELD_ACCESS,
                new SourceLocation(studentPath, 7, 16, 7, 21)
        );

        MemberReference methodCall = new MemberReference(
                "service.StudentService",
                "service.StudentService#evaluate(model.Student)",
                MemberReferenceOrigin.METHOD,
                Optional.of("model.Student#isPassing()"),
                Optional.of("model.Student"),
                MemberReferenceKind.METHOD_CALL,
                new SourceLocation(servicePath, 7, 13, 7, 32)
        );

        DependencyEdge dependency = new DependencyEdge(
                "service",
                "model",
                "PARAMETER_TYPE",
                new SourceLocation(servicePath, 6, 29, 6, 36)
        );

        return new ProjectModel(
                root,
                List.of(personFile, studentFile, serviceFile),
                List.of(person, student, service),
                List.of(
                        inheritance,
                        parameterReference,
                        nameFieldType,
                        getNameReturnType
                ),
                List.of(nameAccess, gradeAccess, methodCall),
                List.of(dependency),
                List.of()
        );
    }
}