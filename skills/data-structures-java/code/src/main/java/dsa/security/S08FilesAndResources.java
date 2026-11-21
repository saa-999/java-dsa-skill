package dsa.security;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * S08 — Files and resources. Explanations: references/security/08-files-and-resources.md.
 */
public final class S08FilesAndResources {

    private S08FilesAndResources() { }

    // S08-01 Resource leak (CWE-772, CWE-404, CERT FIO04-J) -----------------------------------------------------

    /** VULNERABLE: if readLine throws, the file handle is never closed; under load the process runs out of descriptors. */
    public static String vulnerableFirstLine(String path) throws IOException {
        BufferedReader r = new BufferedReader(new FileReader(path, StandardCharsets.UTF_8));
        String line = r.readLine();
        r.close();
        return line;
    }

    /** FIXED: try-with-resources closes on every path, including exceptions. */
    public static String fixedFirstLine(Path path) throws IOException {
        try (BufferedReader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return r.readLine();
        }
    }

    // S08-02 Zip Slip: archive entries escaping the target directory (CWE-22, CERT IDS04-J) ---------------------

    /** VULNERABLE: an entry named "../../.bashrc" is written outside the destination. */
    public static void vulnerableUnzip(InputStream zip, Path dest) throws IOException {
        try (ZipInputStream in = new ZipInputStream(zip)) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                Path out = dest.resolve(e.getName());
                Files.createDirectories(out.getParent());
                Files.copy(in, out);
            }
        }
    }

    /**
     * FIXED: normalise each entry path and require it to stay inside dest (Zip Slip), and cap entry count, per-entry
     * size and total size while copying (S08-03 zip bombs: a 42 KB file can expand to petabytes).
     */
    public static long fixedUnzip(InputStream zip, Path dest, long maxTotalBytes, int maxEntries) throws IOException {
        Path base = dest.toAbsolutePath().normalize();
        long total = 0;
        int entries = 0;
        try (ZipInputStream in = new ZipInputStream(zip)) {
            ZipEntry e;
            byte[] buffer = new byte[8192];
            while ((e = in.getNextEntry()) != null) {
                if (++entries > maxEntries) {
                    throw new IOException("too many entries");
                }
                Path out = base.resolve(e.getName()).normalize();
                if (!out.startsWith(base)) {
                    throw new IOException("entry escapes destination: " + e.getName());
                }
                if (e.isDirectory()) {
                    Files.createDirectories(out);
                    continue;
                }
                Files.createDirectories(out.getParent());
                try (OutputStream os = Files.newOutputStream(out, StandardOpenOption.CREATE_NEW)) {
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        total += n; // count real bytes: the declared size in the header can lie
                        if (total > maxTotalBytes) {
                            throw new IOException("archive expands beyond " + maxTotalBytes + " bytes");
                        }
                        os.write(buffer, 0, n);
                    }
                }
            }
        }
        return total;
    }

    // S08-04 Insecure temporary files (CWE-377, CERT FIO03-J) ---------------------------------------------------

    /** VULNERABLE: a predictable name in a shared directory — another user can create or link it first. */
    public static Path vulnerableTempFile() throws IOException {
        Path p = Path.of(System.getProperty("java.io.tmpdir"), "report.tmp");
        Files.writeString(p, "data");
        return p;
    }

    /** FIXED: random name, created atomically, owner-only permissions where supported; delete when done. */
    public static Path fixedTempFile() throws IOException {
        Path p;
        if (supportsPosix()) {
            p = Files.createTempFile("report", ".tmp",
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        } else {
            p = Files.createTempFile("report", ".tmp");
        }
        p.toFile().deleteOnExit(); // backup only; prefer deleting explicitly in a finally block
        return p;
    }

    // S08-05 Overly broad permissions (CWE-732, CERT FIO01-J) ---------------------------------------------------

    /** VULNERABLE: world-readable/writable file holding secrets. */
    public static void vulnerableSaveKey(Path p, String key) throws IOException {
        Files.writeString(p, key);
        if (supportsPosix()) {
            Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-rw-rw-"));
        }
    }

    /** FIXED: create with owner-only permissions from the start (no window where it is readable). */
    public static void fixedSaveKey(Path p, String key) throws IOException {
        if (supportsPosix()) {
            Set<PosixFilePermission> ownerOnly = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.createFile(p, PosixFilePermissions.asFileAttribute(ownerOnly));
            Files.writeString(p, key, StandardOpenOption.TRUNCATE_EXISTING);
        } else {
            Files.writeString(p, key, StandardOpenOption.CREATE_NEW); // on Windows rely on ACLs of a private directory
        }
    }

    // S08-06 Time-of-check to time-of-use (CWE-367) -------------------------------------------------------------

    /** VULNERABLE: between exists() and write, an attacker can create the file or a symlink with that name. */
    public static void vulnerableCreate(Path p, String data) throws IOException {
        if (!Files.exists(p)) {
            Files.writeString(p, data);
        }
    }

    /** FIXED: one atomic operation that fails if the file exists (CREATE_NEW). */
    public static void fixedCreate(Path p, String data) throws IOException {
        Files.writeString(p, data, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    // S08-07 Following symbolic links (CWE-59) ------------------------------------------------------------------

    /** VULNERABLE: "uploads/avatar.png" may be a symlink to /etc/shadow or another user's file. */
    public static byte[] vulnerableReadUpload(Path uploads, String name) throws IOException {
        return Files.readAllBytes(uploads.resolve(name));
    }

    /** FIXED: resolve real paths (following links) and require the real file to be inside the real base directory. */
    public static byte[] fixedReadUpload(Path uploads, String name) throws IOException {
        Path base = uploads.toRealPath();
        Path target = base.resolve(name).normalize();
        if (!target.startsWith(base) || Files.isSymbolicLink(target)) {
            throw new SecurityException("not allowed");
        }
        Path real = target.toRealPath(LinkOption.NOFOLLOW_LINKS);
        if (!real.startsWith(base)) {
            throw new SecurityException("not allowed");
        }
        return Files.readAllBytes(real);
    }

    // S08-08 Unrestricted upload of dangerous file types (CWE-434) ----------------------------------------------

    /** VULNERABLE: keeps the user's file name and extension — "shell.jsp" lands in a web-served directory. */
    public static Path vulnerableStoreUpload(Path webRoot, String fileName, byte[] content) throws IOException {
        Path p = webRoot.resolve(fileName);
        Files.write(p, content);
        return p;
    }

    /**
     * FIXED: allow-list extensions, check the content's magic bytes, size limit, generate the stored name, and store
     * outside the web root (serve through a controller that sets Content-Type and Content-Disposition).
     */
    public static Path fixedStoreUpload(Path storage, String fileName, byte[] content) throws IOException {
        if (content.length > 5_000_000) {
            throw new IllegalArgumentException("file too large");
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        boolean png = lower.endsWith(".png") && content.length > 8
                && (content[0] & 0xFF) == 0x89 && content[1] == 'P' && content[2] == 'N' && content[3] == 'G';
        if (!png) {
            throw new IllegalArgumentException("only PNG images are accepted");
        }
        Path p = storage.resolve(java.util.UUID.randomUUID() + ".png");
        Files.write(p, content, StandardOpenOption.CREATE_NEW);
        return p;
    }

    private static boolean supportsPosix() {
        return java.nio.file.FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }
}
