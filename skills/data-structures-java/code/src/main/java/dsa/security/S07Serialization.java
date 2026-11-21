package dsa.security;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * S07 — Java serialization weaknesses (CWE-502 is in the 2025 CWE Top 25; OWASP A08:2025 Software or Data Integrity
 * Failures). Explanations: references/security/07-serialization.md.
 *
 * <p>Best advice first: do not deserialize untrusted data with Java serialization at all. Use a data format
 * (JSON, Protocol Buffers) parsed into simple records, with schema validation.
 */
public final class S07Serialization {

    private S07Serialization() { }

    // S07-01 Deserialization of untrusted data (CWE-502, CERT SER12-J) ------------------------------------------

    /** VULNERABLE: readObject instantiates any serializable class on the classpath — "gadget chains" reach code execution. */
    public static Object vulnerableRead(byte[] untrusted) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(untrusted))) {
            return in.readObject();
        }
    }

    /**
     * FIXED (when serialization cannot be avoided): an allow-list ObjectInputFilter (Java 9+, JEP 290) plus limits on
     * depth, references, array sizes and total bytes. Everything not listed is rejected before it is instantiated.
     */
    public static Object fixedRead(byte[] untrusted) throws IOException, ClassNotFoundException {
        ObjectInputFilter filter = ObjectInputFilter.Config.createFilter(
                "maxdepth=10;maxrefs=1000;maxarray=10000;maxbytes=100000;"
                        + "dsa.security.S07Serialization$Settings;java.lang.String;java.util.ArrayList;!*");
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(untrusted))) {
            in.setObjectInputFilter(filter);
            return in.readObject();
        }
    }

    // S07-02 Serializing sensitive fields (CWE-499, CERT SER03-J) -----------------------------------------------

    /** VULNERABLE: the password is written into every serialized copy (caches, session stores, logs of payloads). */
    public static final class VulnerableUser implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        String name;
        String password;
    }

    /** FIXED: sensitive fields are transient (or never stored in the serializable object at all). */
    public static final class FixedUser implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        String name;
        transient char[] password;
    }

    // S07-03 Invariants bypassed by default deserialization (CERT SER07-J, SER06-J) -----------------------------

    /** VULNERABLE: the constructor validates start <= end, but deserialization skips constructors entirely. */
    public static final class VulnerablePeriod implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private final Date start;
        private final Date end;

        public VulnerablePeriod(Date start, Date end) {
            if (start.after(end)) {
                throw new IllegalArgumentException("start after end");
            }
            this.start = new Date(start.getTime());
            this.end = new Date(end.getTime());
        }
    }

    /** FIXED: re-validate and defensively copy in readObject (or use the serialization proxy pattern, Effective Java item 90). */
    public static final class FixedPeriod implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private Date start;
        private Date end;

        public FixedPeriod(Date start, Date end) {
            this.start = new Date(start.getTime());
            this.end = new Date(end.getTime());
            validate();
        }

        private void validate() {
            if (start == null || end == null || start.after(end)) {
                throw new IllegalArgumentException("invalid period");
            }
        }

        @Serial
        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject();
            start = new Date(start.getTime()); // defensive copies: the stream could hold shared references
            end = new Date(end.getTime());
            try {
                validate();
            } catch (IllegalArgumentException e) {
                throw new InvalidObjectException(e.getMessage());
            }
        }
    }

    // S07-04 Overridable method called from readObject (CERT SER09-J) -------------------------------------------

    /** VULNERABLE: a subclass override runs on a half-deserialized object. */
    public static class VulnerableWidget implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        @Serial
        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject();
            afterLoad(); // overridable
        }

        protected void afterLoad() { }
    }

    /** FIXED: readObject calls only private or final methods. */
    public static final class FixedWidget implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        private transient List<String> cache = new ArrayList<>();

        @Serial
        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject();
            rebuildCache();
        }

        private void rebuildCache() { cache = new ArrayList<>(); }

        public int cacheSize() { return cache.size(); }
    }

    // S07-05 Missing serialVersionUID (CERT SER00-J) ------------------------------------------------------------

    /** VULNERABLE: the computed UID changes with harmless edits; old data fails to load (availability) or tempts teams
     *  into disabling checks. */
    @SuppressWarnings("serial")
    public static final class VulnerableSettings implements Serializable {
        String theme;
    }

    /** FIXED: an explicit, managed version id. */
    public static final class Settings implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        public String theme = "dark";
    }

    // S07-06 Deserialization bombs: deep nesting and huge collections (CWE-400) ---------------------------------

    /**
     * VULNERABLE: a few hundred bytes describing nested HashSets can take hours to deserialize (hashCode of deeply
     * nested sets), and a declared array length can allocate gigabytes. vulnerableRead has no limits.
     * FIXED: the maxdepth / maxarray / maxrefs / maxbytes limits in {@link #fixedRead(byte[])} bound both.
     */
    public static String bombNote() {
        return "see fixedRead: maxdepth, maxarray, maxrefs, maxbytes";
    }
}
