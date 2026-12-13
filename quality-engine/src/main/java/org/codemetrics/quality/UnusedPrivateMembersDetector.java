package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.*;

public class UnusedPrivateMembersDetector {

    public QualityReport detect(
            ProjectModel project,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(severity);

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        Set<String> referencedMembers = new HashSet<>();
        Set<String> incompleteOwners = new HashSet<>();

        boolean projectIncomplete = false;

        for (MemberReference reference : project.getMemberReferences()) {

            if (reference.getTargetMemberId().isPresent()) {

                referencedMembers.add(
                        reference.getTargetMemberId().get()
                );
            }

            if (reference.getTargetMemberId().isEmpty()
                    || reference.getTargetOwnerClassName().isEmpty()) {

                if (reference.getTargetOwnerClassName().isPresent()) {

                    incompleteOwners.add(
                            reference.getTargetOwnerClassName().get()
                    );

                } else {

                    projectIncomplete = true;
                }
            }
        }

        for (AnalysisDiagnostic diagnostic : project.getDiagnostics()) {

            if (diagnostic.getSeverity() == DiagnosticSeverity.ERROR
                    || diagnostic.getCode().equals("MISSING_SOURCE_POSITION")
                    || diagnostic.getCode().equals("UNSUPPORTED_CONSTRUCT")
                    || diagnostic.getCode().equals("DUPLICATE_CLASS_IDENTIFIER")) {

                projectIncomplete = true;
            }

            if (diagnostic.getCode().equals("UNRESOLVED_MEMBER")) {

                boolean representedByReference =
                        project.getMemberReferences().stream()
                                .anyMatch(reference ->
                                        diagnostic.getAffectedElementId()
                                                .filter(reference.getSourceElementId()::equals)
                                                .isPresent()
                                                && reference.getTargetMemberId().isEmpty()
                                );

                if (!representedByReference) {
                    projectIncomplete = true;
                }
            }
        }

        for (ClassInfo classInfo : project.getClasses()) {

            boolean incomplete = projectIncomplete
                    || incompleteOwners.contains(
                    classInfo.getQualifiedName()
            );

            for (FieldInfo field : classInfo.getFields()) {

                if (!field.getModifiers().contains(Modifier.PRIVATE)) {
                    continue;
                }

                evaluateMember(
                        field.getId(),
                        "field",
                        field.getLocation(),
                        referencedMembers,
                        incomplete,
                        severity,
                        findings,
                        diagnostics
                );
            }

            for (MethodInfo method : classInfo.getMethods()) {

                if (!method.getModifiers().contains(Modifier.PRIVATE)) {
                    continue;
                }

                String kind =
                        method.getKind() == MemberKind.CONSTRUCTOR
                                ? "constructor"
                                : "method";

                evaluateMember(
                        method.getId(),
                        kind,
                        method.getLocation(),
                        referencedMembers,
                        incomplete,
                        severity,
                        findings,
                        diagnostics
                );
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private void evaluateMember(
            String memberId,
            String kind,
            SourceLocation location,
            Set<String> referencedMembers,
            boolean incomplete,
            FindingSeverity severity,
            List<QualityFinding> findings,
            List<AnalysisDiagnostic> diagnostics) {

        if (referencedMembers.contains(memberId)) {
            return;
        }

        if (incomplete) {

            diagnostics.add(new AnalysisDiagnostic(
                    "INCOMPLETE_REFERENCE_ANALYSIS",
                    DiagnosticSeverity.ERROR,
                    "Cannot reliably determine whether private "
                            + kind + " is unused: " + memberId,
                    Optional.of(location),
                    Optional.of(memberId)
            ));

            return;
        }

        findings.add(new QualityFinding(
                "UNUSED_PRIVATE_MEMBERS",
                severity,
                "Potentially unused private " + kind + ": "
                        + memberId
                        + " (no resolved reference found)",
                Optional.of(memberId),
                Optional.of(location)
        ));
    }
}