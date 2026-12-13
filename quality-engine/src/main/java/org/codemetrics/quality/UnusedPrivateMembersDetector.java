package org.codemetrics.quality;

import org.codemetrics.model.AnalysisDiagnostic;
import org.codemetrics.model.ClassInfo;
import org.codemetrics.model.DiagnosticSeverity;
import org.codemetrics.model.FieldInfo;
import org.codemetrics.model.FindingSeverity;
import org.codemetrics.model.MemberKind;
import org.codemetrics.model.MemberReference;
import org.codemetrics.model.MethodInfo;
import org.codemetrics.model.Modifier;
import org.codemetrics.model.ProjectModel;
import org.codemetrics.model.QualityFinding;
import org.codemetrics.model.QualityReport;
import org.codemetrics.model.SourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class UnusedPrivateMembersDetector {

    public QualityReport detect(
            ProjectModel project,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(severity);

        ReferenceAnalysis analysis = analyzeReferences(project);

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        for (ClassInfo classInfo : project.getClasses()) {

            boolean incomplete =
                    analysis.isIncomplete(
                            classInfo.getQualifiedName()
                    );

            for (PrivateMember member : collectPrivateMembers(classInfo)) {

                if (analysis.isReferenced(member.id())) {
                    continue;
                }

                if (incomplete) {
                    diagnostics.add(createDiagnostic(member));
                } else {
                    findings.add(createFinding(member, severity));
                }
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private ReferenceAnalysis analyzeReferences(
            ProjectModel project) {

        Set<String> referencedMembers = new HashSet<>();
        Set<String> incompleteOwners = new HashSet<>();
        Set<String> unresolvedSources = new HashSet<>();

        boolean projectIncomplete = false;

        for (MemberReference reference : project.getMemberReferences()) {

            Optional<String> targetId =
                    reference.getTargetMemberId();

            Optional<String> owner =
                    reference.getTargetOwnerClassName();

            if (targetId.isPresent()) {
                referencedMembers.add(targetId.get());
            } else {
                unresolvedSources.add(
                        reference.getSourceElementId()
                );
            }

            if (owner.isEmpty()) {
                projectIncomplete = true;
            } else if (targetId.isEmpty()) {
                incompleteOwners.add(owner.get());
            }
        }

        if (hasGlobalDiagnostic(
                project.getDiagnostics(),
                unresolvedSources)) {

            projectIncomplete = true;
        }

        return new ReferenceAnalysis(
                referencedMembers,
                incompleteOwners,
                projectIncomplete
        );
    }

    private boolean hasGlobalDiagnostic(
            List<AnalysisDiagnostic> diagnostics,
            Set<String> unresolvedSources) {

        for (AnalysisDiagnostic diagnostic : diagnostics) {

            if (affectsEntireProject(diagnostic)
                    || isUnrepresentedDiagnostic(
                    diagnostic,
                    unresolvedSources)) {

                return true;
            }
        }

        return false;
    }

    private boolean affectsEntireProject(
            AnalysisDiagnostic diagnostic) {

        return diagnostic.getSeverity() == DiagnosticSeverity.ERROR
                || diagnostic.getCode().equals("MISSING_SOURCE_POSITION")
                || diagnostic.getCode().equals("UNSUPPORTED_CONSTRUCT")
                || diagnostic.getCode().equals("DUPLICATE_CLASS_IDENTIFIER");
    }

    private boolean isUnrepresentedDiagnostic(
            AnalysisDiagnostic diagnostic,
            Set<String> unresolvedSources) {

        return diagnostic.getCode().equals("UNRESOLVED_MEMBER")
                && diagnostic.getAffectedElementId()
                .filter(unresolvedSources::contains)
                .isEmpty();
    }

    private List<PrivateMember> collectPrivateMembers(
            ClassInfo classInfo) {

        List<PrivateMember> members = new ArrayList<>();

        for (FieldInfo field : classInfo.getFields()) {

            if (field.getModifiers().contains(Modifier.PRIVATE)) {

                members.add(new PrivateMember(
                        field.getId(),
                        "field",
                        field.getLocation()
                ));
            }
        }

        for (MethodInfo method : classInfo.getMethods()) {

            if (method.getModifiers().contains(Modifier.PRIVATE)) {

                members.add(new PrivateMember(
                        method.getId(),
                        getMethodKind(method),
                        method.getLocation()
                ));
            }
        }

        return members;
    }

    private String getMethodKind(MethodInfo method) {

        return method.getKind() == MemberKind.CONSTRUCTOR
                ? "constructor"
                : "method";
    }

    private AnalysisDiagnostic createDiagnostic(
            PrivateMember member) {

        return new AnalysisDiagnostic(
                "INCOMPLETE_REFERENCE_ANALYSIS",
                DiagnosticSeverity.ERROR,
                "Cannot reliably determine whether private "
                        + member.kind() + " is unused: "
                        + member.id(),
                Optional.of(member.location()),
                Optional.of(member.id())
        );
    }

    private QualityFinding createFinding(
            PrivateMember member,
            FindingSeverity severity) {

        return new QualityFinding(
                "UNUSED_PRIVATE_MEMBERS",
                severity,
                "Potentially unused private "
                        + member.kind() + ": "
                        + member.id()
                        + " (no resolved reference found)",
                Optional.of(member.id()),
                Optional.of(member.location())
        );
    }

    private record PrivateMember(
            String id,
            String kind,
            SourceLocation location) {
    }

    private record ReferenceAnalysis(
            Set<String> referencedMembers,
            Set<String> incompleteOwners,
            boolean projectIncomplete) {

        private ReferenceAnalysis {
            referencedMembers = Set.copyOf(referencedMembers);
            incompleteOwners = Set.copyOf(incompleteOwners);
        }

        private boolean isReferenced(String memberId) {
            return referencedMembers.contains(memberId);
        }

        private boolean isIncomplete(String classId) {
            return projectIncomplete
                    || incompleteOwners.contains(classId);
        }
    }
}