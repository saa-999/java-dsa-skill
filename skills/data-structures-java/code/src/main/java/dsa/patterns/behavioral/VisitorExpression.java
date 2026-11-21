package dsa.patterns.behavioral;

import dsa.patterns.behavioral.InterpreterExpression.BinOp;
import dsa.patterns.behavioral.InterpreterExpression.Expr;
import dsa.patterns.behavioral.InterpreterExpression.Num;
import dsa.patterns.behavioral.InterpreterExpression.Var;

/**
 * Visitor (GoF p. 331): add new operations to a set of classes without changing those classes.
 *
 * <p>Example: the expression tree from {@link InterpreterExpression} gets two new operations here — printing in infix
 * form and constant folding (simplifying {@code 2 * 3 + x} to {@code 6 + x}) — and the node classes are not edited.
 * Each node's {@code accept} calls the visitor method for its own type ("double dispatch": the operation chosen depends
 * on both the visitor and the node type).
 *
 * <p>Trade-off: adding an <i>operation</i> is easy (one new visitor), adding a <i>node type</i> is hard (every visitor
 * must change). Use Visitor when the node set is stable and operations keep growing (compilers, document exporters).
 *
 * <p>Modern Java alternative: make {@code Expr} a sealed interface of records and use pattern matching
 * ({@code switch} patterns are final in Java 21). The compiler then checks that every node type is handled.
 * This project targets Java 17, so the classic visitor is shown.
 */
public final class VisitorExpression {

    private VisitorExpression() { }

    public interface ExprVisitor<R> {
        R visitNum(Num n);

        R visitVar(Var v);

        R visitBinOp(BinOp b);
    }

    /** Operation 1: fully parenthesised infix text. */
    public static final class InfixPrinter implements ExprVisitor<String> {
        @Override
        public String visitNum(Num n) { return Long.toString(n.value()); }

        @Override
        public String visitVar(Var v) { return v.name(); }

        @Override
        public String visitBinOp(BinOp b) {
            return "(" + b.left().accept(this) + " " + b.op() + " " + b.right().accept(this) + ")";
        }
    }

    /** Operation 2: constant folding — evaluate every subtree that contains no variables. */
    public static final class ConstantFolder implements ExprVisitor<Expr> {
        @Override
        public Expr visitNum(Num n) { return n; }

        @Override
        public Expr visitVar(Var v) { return v; }

        @Override
        public Expr visitBinOp(BinOp b) {
            Expr l = b.left().accept(this);
            Expr r = b.right().accept(this);
            BinOp rebuilt = new BinOp(b.op(), l, r);
            if (l instanceof Num && r instanceof Num) {
                return new Num(rebuilt.evaluate(java.util.Map.of())); // both sides constant: compute now
            }
            return rebuilt;
        }
    }

    /** Operation 3: count nodes (shows how cheap a new operation is). */
    public static final class NodeCounter implements ExprVisitor<Integer> {
        @Override
        public Integer visitNum(Num n) { return 1; }

        @Override
        public Integer visitVar(Var v) { return 1; }

        @Override
        public Integer visitBinOp(BinOp b) { return 1 + b.left().accept(this) + b.right().accept(this); }
    }
}
