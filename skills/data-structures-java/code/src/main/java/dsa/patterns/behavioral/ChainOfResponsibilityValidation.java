package dsa.patterns.behavioral;

import java.text.Normalizer;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Chain of Responsibility (GoF p. 223): pass a request along a chain of handlers; each one handles it or passes it on.
 *
 * <p>Example: input validation for a username. Each rule is a small handler; the chain stops at the first failure.
 * New rules are added without editing existing ones (open/closed), and the order is explicit in one place.
 *
 * <p>Security detail (CERT IDS01-J, IDS11-J): normalise first, then validate, and validate the exact string you will
 * use. Validating "ｅｖｉｌ" (full-width letters) and then normalising it to "evil" would let it bypass a blacklist.
 * Hence {@link Normalize} is the first handler and passes the normalised value down the chain.
 *
 * <p>Other uses: servlet filters, logging levels, event bubbling in GUIs, middleware pipelines.
 * Risk: a request may fall off the end unhandled — define what happens then (here: it is accepted).
 */
public final class ChainOfResponsibilityValidation {

    private ChainOfResponsibilityValidation() { }

    /** Handler: either rejects (returns an error) or forwards to the next handler. */
    public abstract static class Handler {
        private Handler next;

        public final Handler then(Handler nextHandler) {
            this.next = Objects.requireNonNull(nextHandler, "nextHandler");
            return nextHandler; // allows a.then(b).then(c)
        }

        /** @return an error message, or empty if the whole chain accepted the input */
        public final Optional<String> handle(String input) {
            Optional<String> error = check(input);
            if (error.isPresent()) {
                return error;
            }
            return next == null ? Optional.empty() : next.handle(transform(input));
        }

        protected abstract Optional<String> check(String input);

        /** Handlers may pass a transformed value downstream (used by Normalize). */
        protected String transform(String input) {
            return input;
        }
    }

    public static final class NotNull extends Handler {
        @Override
        protected Optional<String> check(String input) {
            return input == null ? Optional.of("input is required") : Optional.empty();
        }
    }

    public static final class Normalize extends Handler {
        @Override
        protected Optional<String> check(String input) {
            return Optional.empty();
        }

        @Override
        protected String transform(String input) {
            return Normalizer.normalize(input, Normalizer.Form.NFKC); // compatibility forms fold full-width letters
        }
    }

    public static final class MaxLength extends Handler {
        private final int max;

        public MaxLength(int max) {
            this.max = max;
        }

        @Override
        protected Optional<String> check(String input) {
            return input.length() > max ? Optional.of("longer than " + max + " characters") : Optional.empty();
        }
    }

    /** Allow-list (accept known-good) is safer than a deny-list (reject known-bad). */
    public static final class AllowedCharacters extends Handler {
        private static final Pattern ALLOWED = Pattern.compile("[a-z0-9_]{3,}"); // linear-time regex: no nested quantifiers

        @Override
        protected Optional<String> check(String input) {
            return ALLOWED.matcher(input).matches()
                    ? Optional.empty()
                    : Optional.of("only lowercase letters, digits and _ (at least 3)");
        }
    }

    public static final class Reserved extends Handler {
        private final List<String> reserved;

        public Reserved(List<String> reserved) {
            this.reserved = List.copyOf(reserved); // defensive, immutable copy
        }

        @Override
        protected Optional<String> check(String input) {
            return reserved.contains(input) ? Optional.of("name is reserved") : Optional.empty();
        }
    }

    /** Builds the standard username chain. */
    public static Handler usernameChain() {
        Handler head = new NotNull();
        head.then(new MaxLength(64))           // cheap length check before expensive work (also bounds the regex input)
            .then(new Normalize())
            .then(new MaxLength(32))
            .then(new AllowedCharacters())
            .then(new Reserved(List.of("admin", "root", "system")));
        return head;
    }
}
