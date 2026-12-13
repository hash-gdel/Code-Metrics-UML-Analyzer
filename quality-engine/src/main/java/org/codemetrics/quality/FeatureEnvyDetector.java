package org.codemetrics.quality;

import org.codemetrics.model.*;

import java.util.*;

public class FeatureEnvyDetector {

    public QualityReport detect(
            ProjectModel project,
            int maxForeignAccesses,
            FindingSeverity severity) {

        Objects.requireNonNull(project);
        Objects.requireNonNull(severity);

        if (maxForeignAccesses < 0) {
            throw new IllegalArgumentException(
                    "Feature Envy threshold cannot be negative"
            );
        }

        List<QualityFinding> findings = new ArrayList<>();
        List<AnalysisDiagnostic> diagnostics = new ArrayList<>();

        Map<String, List<MemberReference>> referencesByMethod =
                indexReferences(project);

        Set<String> incompleteElements = new HashSet<>();

        boolean projectIncomplete = false;

        for (AnalysisDiagnostic diagnostic : project.getDiagnostics()) {

            if (diagnostic.getCode().equals("UNRESOLVED_MEMBER")
                    || diagnostic.getCode().equals("MISSING_SOURCE_POSITION")) {

                if (diagnostic.getAffectedElementId().isPresent()) {
                    incompleteElements.add(
                            diagnostic.getAffectedElementId().get()
                    );
                } else {
                    projectIncomplete = true;
                }
            }

            if (diagnostic.getSeverity() == DiagnosticSeverity.ERROR
                    || diagnostic.getCode().equals("UNSUPPORTED_CONSTRUCT")
                    || diagnostic.getCode().equals("DUPLICATE_CLASS_IDENTIFIER")) {

                projectIncomplete = true;
            }
        }

        for (ClassInfo classInfo : project.getClasses()) {

            for (MethodInfo method : classInfo.getMethods()) {

                if (method.getKind() != MemberKind.METHOD
                        || method.getModifiers().contains(Modifier.ABSTRACT)
                        || method.getModifiers().contains(Modifier.NATIVE)) {

                    continue;
                }

                List<MemberReference> references =
                        referencesByMethod.getOrDefault(
                                method.getId(),
                                List.of()
                        );

                int localAccesses = 0;
                int foreignAccesses = 0;

                boolean incomplete = projectIncomplete
                        || incompleteElements.contains(method.getId())
                        || incompleteElements.contains(
                        method.getDeclaringClassName()
                );

                for (MemberReference reference : references) {

                    if (reference.getTargetMemberId().isEmpty()
                            || reference.getTargetOwnerClassName().isEmpty()) {

                        incomplete = true;
                        continue;
                    }

                    String owner =
                            reference.getTargetOwnerClassName().get();

                    if (owner.equals(method.getDeclaringClassName())) {
                        localAccesses++;
                    } else {
                        foreignAccesses++;
                    }
                }

                if (incomplete) {

                    diagnostics.add(new AnalysisDiagnostic(
                            "INCOMPLETE_REFERENCE_ANALYSIS",
                            DiagnosticSeverity.ERROR,
                            "Cannot reliably evaluate Feature Envy for "
                                    + method.getId(),
                            Optional.of(method.getLocation()),
                            Optional.of(method.getId())
                    ));

                    continue;
                }

                if (foreignAccesses > localAccesses
                        && foreignAccesses > maxForeignAccesses) {

                    findings.add(new QualityFinding(
                            "FEATURE_ENVY",
                            severity,
                            "Feature Envy: " + method.getId()
                                    + " (local accesses: " + localAccesses
                                    + ", foreign accesses: " + foreignAccesses
                                    + ", threshold: " + maxForeignAccesses
                                    + ")",
                            Optional.of(method.getId()),
                            Optional.of(method.getLocation())
                    ));
                }
            }
        }

        return new QualityReport(
                findings,
                List.of(),
                diagnostics
        );
    }

    private Map<String, List<MemberReference>> indexReferences(
            ProjectModel project) {

        Map<String, List<MemberReference>> index =
                new HashMap<>();

        for (MemberReference reference : project.getMemberReferences()) {

            if (reference.getOrigin() != MemberReferenceOrigin.METHOD) {
                continue;
            }

            if (reference.getKind() != MemberReferenceKind.METHOD_CALL
                    && reference.getKind() != MemberReferenceKind.FIELD_ACCESS) {

                continue;
            }

            index.computeIfAbsent(
                    reference.getSourceElementId(),
                    id -> new ArrayList<>()
            ).add(reference);
        }

        return index;
    }
}