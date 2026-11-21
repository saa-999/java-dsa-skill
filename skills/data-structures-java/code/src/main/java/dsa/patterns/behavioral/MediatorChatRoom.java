package dsa.patterns.behavioral;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mediator (GoF p. 273): an object that encapsulates how a set of objects interact, so they do not refer to each other.
 *
 * <p>Example: chat participants never hold references to each other. They talk only to the {@link ChatRoom}, which
 * routes messages (broadcast or direct). With n participants, direct links would be up to n(n−1)/2 references to keep
 * consistent; with a mediator there are n. Adding a rule (mute a user, log every message) changes one class.
 *
 * <p>Risk: the mediator can become a "god object" that knows too much. Keep it about coordination only.
 * Related: Observer (one-to-many notifications) is often used inside a mediator; air-traffic control and GUI dialogs
 * (a dialog coordinating its widgets) are textbook mediators.
 */
public final class MediatorChatRoom {

    private MediatorChatRoom() { }

    public static final class ChatRoom {
        private final Map<String, Participant> members = new LinkedHashMap<>();

        public Participant join(String name) {
            Objects.requireNonNull(name, "name");
            if (members.containsKey(name)) {
                throw new IllegalArgumentException("name taken: " + name);
            }
            Participant p = new Participant(name, this);
            members.put(name, p);
            return p;
        }

        void broadcast(Participant from, String text) {
            for (Participant p : members.values()) {
                if (p != from) {
                    p.receive(from.name() + ": " + text);
                }
            }
        }

        void direct(Participant from, String to, String text) {
            Participant target = members.get(to);
            if (target == null) {
                throw new IllegalArgumentException("no such participant: " + to);
            }
            target.receive("(private) " + from.name() + ": " + text);
        }
    }

    /** Colleague: knows only the mediator. */
    public static final class Participant {
        private final String name;
        private final ChatRoom room;
        private final List<String> inbox = new ArrayList<>();

        private Participant(String name, ChatRoom room) {
            this.name = name;
            this.room = room;
        }

        public String name() { return name; }

        public void say(String text) { room.broadcast(this, text); }

        public void whisper(String to, String text) { room.direct(this, to, text); }

        void receive(String message) { inbox.add(message); }

        public List<String> inbox() { return List.copyOf(inbox); }
    }
}
