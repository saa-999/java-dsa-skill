package dsa.patterns.behavioral;

/**
 * State (GoF p. 305): let an object change its behaviour when its internal state changes, as if it changed class.
 *
 * <p>Example: an order that moves through NEW → PAID → SHIPPED → DELIVERED, or to CANCELLED. Each state decides which
 * transitions are legal. Instead of {@code if (state == ...)} checks scattered across every method, each state object
 * owns its rules, and illegal transitions fail loudly in one place.
 *
 * <p>Java's enums with constant-specific bodies are a compact State implementation: one enum constant per state, the
 * transitions as methods overridden per constant. For states that carry data, use a sealed interface of records.
 *
 * <p>Security relevance: an explicit state machine prevents business-logic attacks such as shipping an unpaid order
 * or refunding twice (OWASP A06:2025 Insecure Design). Transitions are validated on the server, never trusted from the client.
 */
public final class StateOrderWorkflow {

    public enum State {
        NEW {
            @Override
            State pay() { return PAID; }

            @Override
            State cancel() { return CANCELLED; }
        },
        PAID {
            @Override
            State ship() { return SHIPPED; }

            @Override
            State cancel() { return CANCELLED; } // a refund would be triggered here
        },
        SHIPPED {
            @Override
            State deliver() { return DELIVERED; }
        },
        DELIVERED,
        CANCELLED;

        // Default: every transition is illegal unless a state overrides it.
        State pay() { throw illegal("pay"); }

        State ship() { throw illegal("ship"); }

        State deliver() { throw illegal("deliver"); }

        State cancel() { throw illegal("cancel"); }

        IllegalStateException illegal(String action) {
            return new IllegalStateException("cannot " + action + " an order that is " + this);
        }
    }

    private State state = State.NEW;

    public State state() { return state; }

    public void pay() { state = state.pay(); }

    public void ship() { state = state.ship(); }

    public void deliver() { state = state.deliver(); }

    public void cancel() { state = state.cancel(); }
}
