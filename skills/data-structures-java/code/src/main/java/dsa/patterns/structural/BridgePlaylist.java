package dsa.patterns.structural;

import dsa.linear.DoublyLinkedList;
import dsa.linear.DynamicArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bridge (GoF p. 151): decouple an abstraction from its implementation so the two can vary independently.
 *
 * <p>Two hierarchies:
 * <ul>
 *   <li>Abstraction: {@link Playlist} and its refinement {@link ShufflePlaylist} — what users do.</li>
 *   <li>Implementor: {@link TrackStore} with {@link ArrayTrackStore} and {@link LinkedTrackStore} — how tracks are stored.</li>
 * </ul>
 * Without the bridge you would need one class per combination (ArrayPlaylist, LinkedPlaylist, ArrayShufflePlaylist,
 * LinkedShufflePlaylist …): m × n classes. With it, m + n, and the storage can be chosen at run time.
 *
 * <p>Bridge vs Adapter: Adapter makes existing, unrelated interfaces fit after the fact; Bridge is designed up front to
 * keep two dimensions of variation apart. JDBC is a well-known bridge: {@code java.sql} interfaces on one side, each
 * database vendor's driver on the other.
 */
public final class BridgePlaylist {

    private BridgePlaylist() { }

    /** Implementor interface: primitive storage operations only. */
    public interface TrackStore {
        void add(String track);

        String get(int index);

        void removeAt(int index);

        int size();
    }

    /** O(1) random access; removal in the middle is O(n). Good for large, mostly-read playlists. */
    public static final class ArrayTrackStore implements TrackStore {
        private final DynamicArray<String> tracks = new DynamicArray<>();

        @Override
        public void add(String track) { tracks.add(track); }

        @Override
        public String get(int index) { return tracks.get(index); }

        @Override
        public void removeAt(int index) { tracks.remove(index); }

        @Override
        public int size() { return tracks.size(); }
    }

    /** O(1) removal at the ends; indexed access walks. Good for queue-like "play next" usage. */
    public static final class LinkedTrackStore implements TrackStore {
        private final DoublyLinkedList<String> tracks = new DoublyLinkedList<>();

        @Override
        public void add(String track) { tracks.addLast(track); }

        @Override
        public String get(int index) { return tracks.get(index); }

        @Override
        public void removeAt(int index) { tracks.remove(index); }

        @Override
        public int size() { return tracks.size(); }
    }

    /** Abstraction: higher-level operations built only from the implementor's primitives. */
    public static class Playlist {
        protected final TrackStore store;

        public Playlist(TrackStore store) {
            this.store = Objects.requireNonNull(store, "store");
        }

        public void add(String track) {
            if (track == null || track.isBlank()) {
                throw new IllegalArgumentException("track name required");
            }
            store.add(track);
        }

        /** Plays (returns) the tracks in order. */
        public List<String> playOrder() {
            List<String> out = new ArrayList<>(store.size());
            for (int i = 0; i < store.size(); i++) {
                out.add(store.get(i));
            }
            return out;
        }

        public int size() { return store.size(); }
    }

    /** Refined abstraction: changes behaviour without knowing which store is underneath. */
    public static final class ShufflePlaylist extends Playlist {
        private final Random random;

        public ShufflePlaylist(TrackStore store, long seed) {
            super(store);
            this.random = new Random(seed); // seeded for reproducible shuffles; not for security
        }

        /** Fisher–Yates shuffle of the play order: every permutation equally likely, O(n). */
        @Override
        public List<String> playOrder() {
            List<String> order = super.playOrder();
            for (int i = order.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                String t = order.get(i);
                order.set(i, order.get(j));
                order.set(j, t);
            }
            return order;
        }
    }
}
