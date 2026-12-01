package org.codemetrics.analysis;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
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
                     DO_WHILE_LOOP -> decisionPoints++;

                default -> {
                }
            }

            return super.scan(tree, unused);
        }

        @Override
        public Void visitClass(ClassTree node, Void unused) {
            return null;
        }
    }
}