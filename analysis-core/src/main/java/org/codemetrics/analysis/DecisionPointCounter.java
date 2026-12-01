package org.codemetrics.analysis;

import java.util.List;

import com.sun.source.tree.CaseTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.SwitchExpressionTree;
import com.sun.source.tree.SwitchTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.TreeScanner;

final class DecisionPointCounter {

    static int count(MethodTree method) {
        Counter counter = new Counter();

        counter.scan(method.getBody(), null);

        return counter.decisionPoints;
    }

    private static class Counter extends TreeScanner<Void, Void> {

        private int decisionPoints;

        @Override
        public Void scan(Tree tree, Void unused) {
            if (tree == null) {
                return null;
            }

            switch (tree.getKind()) {
                case IF,
                     FOR_LOOP,
                     ENHANCED_FOR_LOOP,
                     WHILE_LOOP,
                     DO_WHILE_LOOP,
                     CATCH,
                     CONDITIONAL_EXPRESSION,
                     CONDITIONAL_AND,
                     CONDITIONAL_OR -> decisionPoints++;

                default -> {
                }
            }

            return super.scan(tree, unused);
        }

        @Override
        public Void visitClass(ClassTree node, Void unused) {
            return null;
        }

        @Override
        public Void visitSwitch(SwitchTree node, Void unused) {
            countCaseGroups(node.getCases());

            return super.visitSwitch(node, unused);
        }

        @Override
        public Void visitSwitchExpression(
                SwitchExpressionTree node,
                Void unused
        ) {
            countCaseGroups(node.getCases());

            return super.visitSwitchExpression(node, unused);
        }

        private void countCaseGroups(
                List<? extends CaseTree> cases
        ) {
            boolean hasNonDefaultLabel = false;

            for (CaseTree caseTree : cases) {
                if (!caseTree.getExpressions().isEmpty()) {
                    hasNonDefaultLabel = true;
                }

                boolean groupEnds =
                        caseTree.getCaseKind() == CaseTree.CaseKind.RULE
                        || !caseTree.getStatements().isEmpty();

                if (groupEnds) {
                    if (hasNonDefaultLabel) {
                        decisionPoints++;
                    }

                    hasNonDefaultLabel = false;
                }
            }

            if (hasNonDefaultLabel) {
                decisionPoints++;
            }
        }
    }
}