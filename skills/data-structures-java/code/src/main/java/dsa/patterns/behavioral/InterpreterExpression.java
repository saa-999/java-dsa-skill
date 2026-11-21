package dsa.patterns.behavioral;

import dsa.linear.ArrayStack;

import java.util.Map;
import java.util.Objects;

/**
 * Interpreter (GoF p. 243): represent the grammar of a small language as classes, and interpret sentences by
 * evaluating a tree of those classes.
 *
 * <p>Example: arithmetic expressions. Grammar:
 * <pre>
 * expr := number | variable | expr '+' expr | expr '*' expr | expr '-' expr
 * </pre>
 * Each rule is a class implementing {@link Expr}; the sentence is an abstract syntax tree (a Composite) and
 * {@code evaluate} walks it in postorder. {@link #parsePostfix(String)} builds the tree from postfix notation with a
 * stack — the classic stack application.
 *
 * <p>The same tree is reused by {@link VisitorExpression}, which adds operations without touching these classes.
 *
 * <p>When it fits: small, stable grammars (rules engines, filters, configuration expressions). For larger languages use
 * a parser generator. Security: never build an interpreter that can reach files, reflection or the OS from user input
 * without a strict allow-list (code injection, CWE-94); bound input size and tree depth.
 */
public final class InterpreterExpression {

    private InterpreterExpression() { }

    /** Abstract expression. The accept method is the hook for the Visitor pattern. */
    public interface Expr {
        long evaluate(Map<String, Long> env);

        <R> R accept(VisitorExpression.ExprVisitor<R> visitor);
    }

    public record Num(long value) implements Expr {
        @Override
        public long evaluate(Map<String, Long> env) { return value; }

        @Override
        public <R> R accept(VisitorExpression.ExprVisitor<R> v) { return v.visitNum(this); }
    }

    public record Var(String name) implements Expr {
        public Var {
            Objects.requireNonNull(name, "name");
        }

        @Override
        public long evaluate(Map<String, Long> env) {
            Long v = env.get(name);
            if (v == null) {
                throw new IllegalArgumentException("unbound variable " + name);
            }
            return v;
        }

        @Override
        public <R> R accept(VisitorExpression.ExprVisitor<R> v) { return v.visitVar(this); }
    }

    /** Binary operation. {@code Math.*Exact} turns silent overflow into an exception (CWE-190). */
    public record BinOp(char op, Expr left, Expr right) implements Expr {
        public BinOp {
            if ("+-*".indexOf(op) < 0) {
                throw new IllegalArgumentException("unknown operator " + op);
            }
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public long evaluate(Map<String, Long> env) {
            long a = left.evaluate(env);
            long b = right.evaluate(env);
            return switch (op) {
                case '+' -> Math.addExact(a, b);
                case '-' -> Math.subtractExact(a, b);
                default -> Math.multiplyExact(a, b);
            };
        }

        @Override
        public <R> R accept(VisitorExpression.ExprVisitor<R> v) { return v.visitBinOp(this); }
    }

    /**
     * Parses space-separated postfix ("3 x + 2 *") into a tree. Operands are pushed; an operator pops two operands and
     * pushes the combined node. A valid expression leaves exactly one node on the stack.
     */
    public static Expr parsePostfix(String source) {
        Objects.requireNonNull(source, "source");
        if (source.length() > 10_000) {
            throw new IllegalArgumentException("expression too long"); // bounds tree size and recursion depth
        }
        ArrayStack<Expr> stack = new ArrayStack<>();
        for (String token : source.trim().split("\\s+")) {
            if (token.length() == 1 && "+-*".contains(token)) {
                if (stack.size() < 2) {
                    throw new IllegalArgumentException("operator " + token + " needs two operands");
                }
                Expr right = stack.pop();
                Expr left = stack.pop();
                stack.push(new BinOp(token.charAt(0), left, right));
            } else if (token.matches("-?\\d{1,18}")) {      // at most 18 digits: always fits in a long
                stack.push(new Num(Long.parseLong(token)));
            } else if (token.matches("[a-zA-Z_]\\w{0,30}")) {
                stack.push(new Var(token));
            } else {
                throw new IllegalArgumentException("bad token: " + token);
            }
        }
        if (stack.size() != 1) {
            throw new IllegalArgumentException("malformed expression");
        }
        return stack.pop();
    }
}
