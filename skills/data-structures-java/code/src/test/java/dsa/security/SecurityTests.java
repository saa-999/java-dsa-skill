package dsa.security;

import dsa.tests.Check;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.InvalidClassException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.w3c.dom.Document;

/**
 * Proves that each fixed version blocks the attack and, where it is safe to run offline, that the vulnerable version
 * really is vulnerable. Nothing here touches the network or files outside a temporary directory.
 */
public final class SecurityTests {

    private SecurityTests() { }

    public static void run() throws Exception {
        injection();
        numeric();
        dataStructures();
        objectDesign();
        exceptions();
        concurrency();
        serialization();
        files();
        crypto();
        auth();
        web();
        logging();
        config();
    }

    private static void injection() throws Exception {
        Check.assertTrue(S01Injection.vulnerableLdapFilter("*)(uid=*").contains("(uid=*)(uid=*"), "LDAP: injection alters filter");
        Check.assertEquals("(&(uid=\\2a\\29\\28uid=\\2a)(objectClass=person))", S01Injection.fixedLdapFilter("*)(uid=*"),
                "LDAP: special characters escaped");

        Document doc = S01Injection.fixedParse("<users><user><name>ali</name></user><user><name>sara</name></user></users>");
        Check.assertEquals(2, S01Injection.vulnerableXPath(doc, "' or '1'='1").getLength(), "XPath: injection returns all");
        Check.assertEquals(0, S01Injection.fixedXPath(doc, "' or '1'='1").getLength(), "XPath: variable binding is literal");
        Check.assertEquals(1, S01Injection.fixedXPath(doc, "sara").getLength(), "XPath: normal lookup works");

        Path secret = Files.createTempFile("xxe", ".txt");
        Files.writeString(secret, "TOP-SECRET");
        String xxe = "<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY x SYSTEM \"" + secret.toUri() + "\">]><r>&x;</r>";
        Check.assertEquals("TOP-SECRET", S01Injection.vulnerableParse(xxe).getDocumentElement().getTextContent(),
                "XXE: default parser reads a local file");
        Check.assertThrows(org.xml.sax.SAXParseException.class, () -> S01Injection.fixedParse(xxe), "XXE: DOCTYPE refused");
        Files.delete(secret);

        String injected = S01Injection.vulnerableOrderXml("book", "1</qty><price>0</price><qty>1");
        Check.assertTrue(injected.contains("<price>0</price>"), "XML injection: attacker element inserted");
        Check.assertThrows(NumberFormatException.class,
                () -> S01Injection.fixedOrderXml("book", "1</qty><price>0</price><qty>1"), "XML injection: typed quantity");

        Path base = Files.createTempDirectory("base");
        Check.assertThrows(SecurityException.class, () -> S01Injection.fixedResolve(base, "../../etc/passwd"),
                "Path traversal: escape refused");
        Check.assertTrue(S01Injection.fixedResolve(base, "a/b.txt").startsWith(base.toAbsolutePath().normalize()),
                "Path traversal: normal name allowed");

        Check.assertThrows(IllegalArgumentException.class, () -> S01Injection.fixedPing("8.8.8.8; rm -rf ~"),
                "Command injection: metacharacters rejected");
        Check.assertThrows(IllegalArgumentException.class, () -> S01Injection.fixedPing("-f"), "Command injection: option rejected");
        Check.assertEquals(List.of("ping", "-c", "1", "example.org"), S01Injection.fixedPing("example.org").command(),
                "Command injection: argument list, no shell");
        Check.assertThrows(IllegalArgumentException.class, () -> S01Injection.fixedOrderByClause("name; DROP TABLE x"),
                "SQL: identifier allow-list");

        Check.assertThrows(java.util.MissingFormatArgumentException.class,
                () -> S01Injection.vulnerableGreeting("%s %s", "secret"), "Format string: user controls format");
        Check.assertEquals("Hello, %s %s", S01Injection.fixedGreeting("%s %s"), "Format string: treated as text");

        long start = System.nanoTime();
        S01Injection.VULNERABLE_REGEX.matcher("a".repeat(18) + "!").matches();
        long vulnerableNanos = System.nanoTime() - start;
        start = System.nanoTime();
        S01Injection.fixedMatches("a".repeat(18) + "!");
        long fixedNanos = System.nanoTime() - start;
        Check.assertTrue(vulnerableNanos > 20 * fixedNanos, "ReDoS: nested quantifier is dramatically slower ("
                + vulnerableNanos / 1_000_000 + " ms vs " + fixedNanos / 1_000 + " µs)");

        Check.assertTrue(S01Injection.vulnerableContains("abc", ".*"), "Regex injection: '.*' matches anything");
        Check.assertFalse(S01Injection.fixedContains("abc", ".*"), "Regex injection: quoted term is literal");
        Check.assertThrows(IllegalArgumentException.class, () -> S01Injection.fixedCreateHandler("java.lang.Runtime"),
                "Unsafe reflection: unknown class refused");

        Map<String, String> ctx = Map.of("secret.apiKey", "KEY-123", "user.name", "x");
        Check.assertTrue(S01Injection.vulnerableWelcome("${secret.apiKey}", ctx).contains("KEY-123"),
                "Template injection: secret leaked");
        Check.assertEquals("Welcome ${secret.apiKey}!", S01Injection.fixedWelcome("${secret.apiKey}"),
                "Template injection: input stays data");

        Check.assertEquals("<script>", S01Injection.vulnerableSanitize("＜script＞"), "Normalize-after-validate bypass");
        Check.assertThrows(IllegalArgumentException.class, () -> S01Injection.fixedSanitize("＜script＞"),
                "Normalize-before-validate blocks it");
        Check.assertEquals("\"'=1+2\"", S01Injection.fixedCsvCell("=1+2"), "CSV injection: formula neutralised");
    }

    private static void numeric() {
        Check.assertTrue(S02Numeric.vulnerableTotal(1_000_000, 3_000) < 0, "Overflow: total wraps negative");
        Check.assertEquals(3_000_000_000L, S02Numeric.fixedTotal(1_000_000, 3_000), "Overflow: exact long total");
        Check.assertThrows(IllegalArgumentException.class, () -> S02Numeric.fixedGrid(70_000, 70_000), "Size overflow guarded");
        Check.assertTrue(S02Numeric.vulnerableMid(1_500_000_000, 2_000_000_000) < 0, "Midpoint overflow");
        Check.assertEquals(1_750_000_000, S02Numeric.fixedMid(1_500_000_000, 2_000_000_000), "Midpoint fixed");
        Check.assertTrue(S02Numeric.vulnerableWithinQuota(100, Integer.MAX_VALUE, 1_000), "Wrap-around passes the quota check");
        Check.assertTrue(S02Numeric.vulnerableWithinQuota(0, -500, 10), "Negative request passes the quota check");
        Check.assertFalse(S02Numeric.fixedWithinQuota(100, Integer.MAX_VALUE, 1_000), "Wide arithmetic rejects it");
        Check.assertThrows(IllegalArgumentException.class, () -> S02Numeric.fixedWithinQuota(0, Integer.MIN_VALUE, 10),
                "Underflow rejected");
        Check.assertThrows(ArithmeticException.class, () -> S02Numeric.vulnerableAverage(10, 0), "Division by zero crashes");
        Check.assertNear(0.0, S02Numeric.fixedAverage(10, 0), 0, "Division by zero handled");
        Object minHash = new Object() {
            @Override
            public int hashCode() { return Integer.MIN_VALUE; }
        };
        Check.assertTrue(S02Numeric.vulnerableBucket(minHash, 10) < 0, "Math.abs(MIN_VALUE) gives a negative index");
        Check.assertTrue(S02Numeric.fixedBucket(minHash, 10) >= 0, "floorMod index is non-negative");
        Check.assertTrue(S02Numeric.vulnerableSizeOk(3_000_000_000L, 1_000_000), "Narrowing cast bypasses size check");
        Check.assertFalse(S02Numeric.fixedSizeOk(3_000_000_000L, 1_000_000), "Wide comparison rejects it");
        Check.assertFalse(S02Numeric.vulnerableEquals(0.1 + 0.2, 0.3), "0.1 + 0.2 != 0.3");
        Check.assertTrue(S02Numeric.fixedEquals(0.1 + 0.2, 0.3, 1e-9), "Tolerance comparison");
        double[] tenCents = new double[10];
        java.util.Arrays.fill(tenCents, 0.1);
        Check.assertFalse(S02Numeric.vulnerableSum(tenCents) == 1.0, "Double money drifts");
        String[] tenCentsText = new String[10];
        java.util.Arrays.fill(tenCentsText, "0.10");
        Check.assertEquals(new BigDecimal("1.00"), S02Numeric.fixedSum(tenCentsText), "BigDecimal money exact");
        Check.assertTrue(S02Numeric.vulnerablePercentOk(Double.NaN), "NaN passes negated range check");
        Check.assertFalse(S02Numeric.fixedPercentOk(Double.NaN), "NaN rejected");
        Check.assertEquals(0, S02Numeric.vulnerableMask(32), "1 << 32 == 1, so the mask is 0");
        Check.assertEquals(-1, S02Numeric.fixedMask(32), "full mask");
        Check.assertFalse(new BigDecimal("0.1").equals(S02Numeric.vulnerableTenCents()), "new BigDecimal(0.1) is not 0.1");
        Check.assertEquals(new BigDecimal("0.10"), S02Numeric.fixedTenCents(), "BigDecimal from string");
    }

    private static void dataStructures() {
        List<String[]> flood = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) {
            flood.add(new String[] {"k" + i, "v"});
        }
        Check.assertThrows(IllegalArgumentException.class, () -> S03DataStructureAttacks.fixedParseParams(flood),
                "Hash flooding: parameter cap");

        S03DataStructureAttacks.FixedCache cache = new S03DataStructureAttacks.FixedCache(100);
        S03DataStructureAttacks.VulnerableCache leak = new S03DataStructureAttacks.VulnerableCache();
        for (int i = 0; i < 10_000; i++) {
            cache.get("ua-" + i);
            leak.get("ua-" + i);
        }
        Check.assertEquals(100, cache.size(), "Bounded cache stays bounded");
        Check.assertEquals(10_000, leak.size(), "Unbounded cache grows with every distinct input");

        S03DataStructureAttacks.TreeNode root = new S03DataStructureAttacks.TreeNode();
        S03DataStructureAttacks.TreeNode cur = root;
        for (int i = 1; i < 200_000; i++) {
            cur.left = new S03DataStructureAttacks.TreeNode();
            cur = cur.left;
        }
        Check.assertThrows(StackOverflowError.class, () -> S03DataStructureAttacks.vulnerableCount(root),
                "Recursion overflows on a crafted chain");
        Check.assertEquals(200_000, S03DataStructureAttacks.fixedCount(root), "Iterative count survives");

        Check.assertFalse(S03DataStructureAttacks.vulnerableLookupAfterMutation(), "Mutated key is lost");
        Check.assertTrue(S03DataStructureAttacks.VULNERABLE_COMPARATOR.compare(Integer.MIN_VALUE, 1) > 0,
                "Subtraction comparator says MIN_VALUE > 1");
        Check.assertTrue(S03DataStructureAttacks.FIXED_COMPARATOR.compare(Integer.MIN_VALUE, 1) < 0, "Integer.compare correct");
        Check.assertEquals(1, S03DataStructureAttacks.vulnerableLeaderboardSize(), "Tie overwrote a player");
        Check.assertEquals(2, S03DataStructureAttacks.fixedLeaderboardSize(), "Tie-break keeps both");
        Check.assertThrows(java.util.ConcurrentModificationException.class,
                () -> S03DataStructureAttacks.vulnerableRemoveBlanks(new ArrayList<>(List.of("a", " ", "b", " ", "c"))),
                "Remove during for-each fails");
        Check.assertEquals(List.of("a", "b"),
                S03DataStructureAttacks.fixedRemoveBlanks(new ArrayList<>(List.of("a", " ", "b"))), "removeIf works");

        S03DataStructureAttacks.VulnerableStack vs = new S03DataStructureAttacks.VulnerableStack();
        S03DataStructureAttacks.FixedStack fs = new S03DataStructureAttacks.FixedStack();
        vs.push("big object");
        fs.push("big object");
        vs.pop();
        fs.pop();
        Check.assertEquals("big object", vs.slot(0), "Loitering reference kept");
        Check.assertEquals(null, fs.slot(0), "Slot cleared");

        Check.assertThrows(IllegalArgumentException.class, () -> S03DataStructureAttacks.fixedReadFrame(2_000_000_000),
                "Untrusted allocation size refused");
        S03DataStructureAttacks.Link a = new S03DataStructureAttacks.Link();
        a.next = new S03DataStructureAttacks.Link();
        a.next.next = a;
        Check.assertThrows(IllegalArgumentException.class, () -> S03DataStructureAttacks.fixedLength(a, 1_000),
                "Cycle detected instead of looping forever");
        Check.assertFalse(S03DataStructureAttacks.vulnerableIsAllowed(List.of(7), 7L), "contains(Long) on List<Integer>");
        Check.assertTrue(S03DataStructureAttacks.fixedIsAllowed(List.of(7), 7L), "type-correct contains");
        Check.assertThrows(ArrayIndexOutOfBoundsException.class, () -> S03DataStructureAttacks.vulnerableSum(new int[] {1}),
                "Off-by-one reads past the end");
        int[] sorted = new int[5_000];
        for (int i = 0; i < sorted.length; i++) {
            sorted[i] = i;
        }
        long t0 = System.nanoTime();
        S03DataStructureAttacks.vulnerableQuickSort(sorted.clone(), 0, sorted.length - 1);
        long slow = System.nanoTime() - t0;
        t0 = System.nanoTime();
        S03DataStructureAttacks.fixedSort(sorted.clone());
        long fast = System.nanoTime() - t0;
        Check.assertTrue(slow > fast, "Fixed-pivot quick sort is slower on sorted input (quadratic)");
    }

    private static void objectDesign() {
        S04ObjectDesign.VulnerableGroup g = new S04ObjectDesign.VulnerableGroup();
        g.members().add("intruder");
        Check.assertEquals(List.of("intruder"), g.members(), "Exposed list modified from outside");
        S04ObjectDesign.FixedGroup fg = new S04ObjectDesign.FixedGroup();
        Check.assertThrows(UnsupportedOperationException.class, () -> fg.members().add("intruder"), "View is read-only");

        String[] perms = {"read"};
        S04ObjectDesign.VulnerablePermissions vp = new S04ObjectDesign.VulnerablePermissions(perms);
        S04ObjectDesign.FixedPermissions fp = new S04ObjectDesign.FixedPermissions(perms);
        perms[0] = "root";
        Check.assertTrue(vp.has("root"), "Caller changed validated state after construction");
        Check.assertFalse(fp.has("root"), "Defensive copy protects state");

        Set<Object> set = new HashSet<>();
        set.add(new S04ObjectDesign.VulnerableToken("t"));
        Check.assertFalse(set.contains(new S04ObjectDesign.VulnerableToken("t")), "equals without hashCode breaks HashSet");
        set.add(new S04ObjectDesign.FixedToken("t"));
        Check.assertTrue(set.contains(new S04ObjectDesign.FixedToken("t")), "record works in HashSet");

        S04ObjectDesign.VulnerablePoint p = new S04ObjectDesign.VulnerablePoint(1, 2);
        S04ObjectDesign.VulnerableColorPoint cp = new S04ObjectDesign.VulnerableColorPoint(1, 2, "red");
        Check.assertTrue(p.equals(cp) && !cp.equals(p), "Asymmetric equals");

        String role = new String("admin".toCharArray());
        Check.assertFalse(S04ObjectDesign.vulnerableIsAdmin(role), "== on strings fails for equal text");
        Check.assertTrue(S04ObjectDesign.fixedIsAdmin(role), "equals works");
        Check.assertFalse(S04ObjectDesign.vulnerableSameId(1000, 1000), "== on boxed 1000 is false");
        Check.assertTrue(S04ObjectDesign.vulnerableSameId(100, 100), "== on boxed 100 is true (cache) — the trap");
        Check.assertTrue(S04ObjectDesign.fixedSameId(1000, 1000), "Objects.equals works");
        Check.assertFalse(S04ObjectDesign.vulnerableSamePin(new char[] {'1'}, new char[] {'1'}), "array equals is identity");
        Check.assertTrue(S04ObjectDesign.fixedSamePin(new char[] {'1'}, new char[] {'1'}), "Arrays.equals compares contents");
        Check.assertTrue(new S04ObjectDesign.VulnerableChild().sawUninitialisedField(), "override ran before field init");
        Check.assertEquals(List.of("ready"), new S04ObjectDesign.FixedService().log(), "private init is safe");
        Check.assertEquals(List.of("saud"), S04ObjectDesign.FIXED_ADMINS, "immutable admin list");
        Check.assertThrows(UnsupportedOperationException.class, () -> S04ObjectDesign.FIXED_ADMINS.set(0, "x"), "cannot modify");
    }

    private static void exceptions() throws Exception {
        Check.assertThrows(NullPointerException.class, () -> S05ExceptionsAndNull.vulnerableCredits(Map.of(), "x"),
                "Unboxing null crashes");
        Check.assertEquals(0, S05ExceptionsAndNull.fixedCredits(Map.of(), "x"), "Absent handled");
        Check.assertTrue(S05ExceptionsAndNull.vulnerableTransfer(-5), "return in finally swallowed the exception");
        Check.assertThrows(IllegalArgumentException.class, () -> S05ExceptionsAndNull.fixedTransfer(-5), "exception propagates");
        java.util.concurrent.locks.ReentrantLock lock = new java.util.concurrent.locks.ReentrantLock();
        Runnable boom = () -> {
            throw new IllegalStateException("boom");
        };
        Check.assertThrows(IllegalStateException.class, () -> S05ExceptionsAndNull.vulnerableLocked(lock, boom), "work fails");
        Check.assertTrue(lock.isLocked(), "Lock leaked after exception");
        lock.unlock();
        Check.assertThrows(IllegalStateException.class, () -> S05ExceptionsAndNull.fixedLocked(lock, boom), "work fails");
        Check.assertFalse(lock.isLocked(), "Lock released in finally");
        String leaked = S05ExceptionsAndNull.vulnerableErrorResponse(new IOException("/srv/app/secrets.properties missing"));
        Check.assertTrue(leaked.contains("/srv/app") && leaked.contains("at "), "Stack trace and path leaked");
        java.util.logging.Logger quiet = java.util.logging.Logger.getAnonymousLogger();
        quiet.setLevel(java.util.logging.Level.OFF);
        String safe = S05ExceptionsAndNull.fixedErrorResponse(new IOException("/srv/app/secrets.properties"), quiet);
        Check.assertFalse(safe.contains("/srv"), "Generic message only");
        Check.assertEquals(0, S05ExceptionsAndNull.vulnerableParse("x"), "Broad catch hides the problem");
        Check.assertThrows(IllegalArgumentException.class, () -> S05ExceptionsAndNull.fixedSetAge(new int[1], -1),
                "Validation without assert");
        Check.assertTrue(S05ExceptionsAndNull.fixedIsBlank(null), "Explicit null check");
    }

    private static void concurrency() throws Exception {
        S06Concurrency.FixedCounter counter = new S06Concurrency.FixedCounter();
        Thread[] threads = new Thread[4];
        for (int t = 0; t < threads.length; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 25_000; i++) {
                    counter.next();
                }
            });
            threads[t].start();
        }
        for (Thread t : threads) {
            t.join();
        }
        Check.assertEquals(100_001L, counter.next(), "Atomic counter loses no updates");

        ConcurrentHashMap<String, String> sessions = new ConcurrentHashMap<>();
        String s1 = S06Concurrency.fixedSession(sessions, "u");
        Check.assertEquals(s1, S06Concurrency.fixedSession(sessions, "u"), "computeIfAbsent creates once");

        S06Concurrency.Account x = new S06Concurrency.Account(1, 1_000);
        S06Concurrency.Account y = new S06Concurrency.Account(2, 1_000);
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 10_000; i++) {
                S06Concurrency.fixedTransfer(x, y, 1);
                S06Concurrency.fixedTransfer(y, x, 1);
            }
        });
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 10_000; i++) {
                S06Concurrency.fixedTransfer(y, x, 1);
                S06Concurrency.fixedTransfer(x, y, 1);
            }
        });
        t1.start();
        t2.start();
        t1.join(10_000);
        t2.join(10_000);
        Check.assertFalse(t1.isAlive() || t2.isAlive(), "Ordered locking: no deadlock");
        Check.assertEquals(2_000L, x.balance() + y.balance(), "Money conserved");
        Check.assertEquals("safe", S06Concurrency.FixedLazy.config().get("mode"), "Holder idiom");
        java.util.concurrent.ExecutorService pool = S06Concurrency.fixedPool();
        pool.shutdown();
        Check.assertTrue(pool.awaitTermination(1, java.util.concurrent.TimeUnit.SECONDS), "Bounded pool shuts down");
    }

    private static void serialization() throws Exception {
        byte[] okBytes = serialize(new S07Serialization.Settings());
        Check.assertTrue(S07Serialization.fixedRead(okBytes) instanceof S07Serialization.Settings, "Allowed class reads");
        byte[] dateBytes = serialize(new Date());
        Check.assertTrue(S07Serialization.vulnerableRead(dateBytes) instanceof Date, "Unfiltered read accepts any class");
        Check.assertThrows(InvalidClassException.class, () -> S07Serialization.fixedRead(dateBytes),
                "Filter rejects classes not on the allow-list");
        List<Object> deep = new ArrayList<>();
        List<Object> curList = deep;
        for (int i = 0; i < 50; i++) {
            List<Object> next = new ArrayList<>();
            curList.add(next);
            curList = next;
        }
        byte[] deepBytes = serialize((java.io.Serializable) deep);
        Check.assertThrows(InvalidClassException.class, () -> S07Serialization.fixedRead(deepBytes), "maxdepth enforced");
        S07Serialization.FixedUser u = new S07Serialization.FixedUser();
        u.name = "saud";
        u.password = "pw".toCharArray();
        String raw = new String(serialize(u), StandardCharsets.ISO_8859_1);
        Check.assertFalse(raw.contains("pw"), "transient password not serialized");
        S07Serialization.FixedPeriod period = new S07Serialization.FixedPeriod(new Date(0), new Date(1000));
        Check.assertTrue(roundTrip(period) instanceof S07Serialization.FixedPeriod, "valid period round-trips");
    }

    private static byte[] serialize(java.io.Serializable o) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bos)) {
            out.writeObject(o);
        }
        return bos.toByteArray();
    }

    private static Object roundTrip(java.io.Serializable o) throws Exception {
        try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(new ByteArrayInputStream(serialize(o)))) {
            return in.readObject();
        }
    }

    private static void files() throws Exception {
        Path dest = Files.createTempDirectory("unzip");
        byte[] slip = zip(Map.of("../evil.txt", "owned".getBytes(StandardCharsets.UTF_8)));
        Check.assertThrows(IOException.class, () -> S08FilesAndResources.fixedUnzip(new ByteArrayInputStream(slip), dest,
                1_000_000, 10), "Zip Slip refused");
        Check.assertFalse(Files.exists(dest.getParent().resolve("evil.txt")), "Nothing written outside");
        byte[] bomb = zip(Map.of("zeros.bin", new byte[5_000_000]));
        Check.assertTrue(bomb.length < 100_000, "Highly compressible payload is small (" + bomb.length + " bytes)");
        Check.assertThrows(IOException.class, () -> S08FilesAndResources.fixedUnzip(new ByteArrayInputStream(bomb), dest,
                1_000_000, 10), "Zip bomb capped by real decompressed size");
        Path ok = Files.createTempDirectory("ok");
        long n = S08FilesAndResources.fixedUnzip(new ByteArrayInputStream(zip(Map.of("a/b.txt", new byte[10]))), ok, 1_000, 10);
        Check.assertEquals(10L, n, "Normal archive extracted");

        Path target = ok.resolve("new.txt");
        S08FilesAndResources.fixedCreate(target, "1");
        Check.assertThrows(java.nio.file.FileAlreadyExistsException.class, () -> S08FilesAndResources.fixedCreate(target, "2"),
                "CREATE_NEW is atomic: second create fails");
        Path tmp = S08FilesAndResources.fixedTempFile();
        Check.assertTrue(Files.exists(tmp), "Secure temp file created");
        Files.delete(tmp);
        Check.assertThrows(IllegalArgumentException.class,
                () -> S08FilesAndResources.fixedStoreUpload(ok, "shell.jsp", "<% x %>".getBytes(StandardCharsets.UTF_8)),
                "Dangerous upload refused");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0};
        Path stored = S08FilesAndResources.fixedStoreUpload(ok, "me.PNG", png);
        Check.assertTrue(stored.getFileName().toString().endsWith(".png") && !stored.getFileName().toString().startsWith("me"),
                "Upload stored under a generated name");
    }

    private static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bos)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    private static void crypto() throws Exception {
        Check.assertEquals(43, S09Crypto.fixedResetToken().length(), "256-bit token, base64url without padding");
        String stored = S09Crypto.fixedHashPassword("correct horse".toCharArray());
        Check.assertTrue(S09Crypto.fixedVerifyPassword("correct horse".toCharArray(), stored), "Password verifies");
        Check.assertFalse(S09Crypto.fixedVerifyPassword("wrong".toCharArray(), stored), "Wrong password fails");
        Check.assertFalse(stored.equals(S09Crypto.fixedHashPassword("correct horse".toCharArray())), "Salt makes hashes unique");
        Check.assertEquals(S09Crypto.vulnerableHashPassword("pw"), S09Crypto.vulnerableHashPassword("pw"),
                "Unsalted hashes repeat (reveals reuse)");

        byte[] k = new byte[32];
        new SecureRandom().nextBytes(k);
        SecretKey key = new SecretKeySpec(k, "AES");
        byte[] block = new byte[32]; // two identical 16-byte blocks
        byte[] ecb = S09Crypto.vulnerableEncrypt(key, block);
        Check.assertTrue(java.util.Arrays.equals(java.util.Arrays.copyOfRange(ecb, 0, 16), java.util.Arrays.copyOfRange(ecb, 16, 32)),
                "ECB leaks repeated blocks");
        byte[] gcm = S09Crypto.fixedEncrypt(key, "hello".getBytes(StandardCharsets.UTF_8));
        Check.assertEquals("hello", new String(S09Crypto.fixedDecrypt(key, gcm), StandardCharsets.UTF_8), "GCM round trip");
        gcm[gcm.length - 1] ^= 1;
        Check.assertThrows(AEADBadTagException.class, () -> S09Crypto.fixedDecrypt(key, gcm), "Tampering detected");
        Check.assertFalse(java.util.Arrays.equals(S09Crypto.fixedEncrypt(key, block), S09Crypto.fixedEncrypt(key, block)),
                "Fresh nonce: same plaintext, different ciphertext");
        Check.assertTrue(java.util.Arrays.equals(S09Crypto.vulnerableEncryptStaticIv(key, block),
                S09Crypto.vulnerableEncryptStaticIv(key, block)), "Static IV: identical ciphertexts");
        Check.assertThrows(IllegalStateException.class, () -> S09Crypto.fixedKey(null), "Missing key fails closed");
        Check.assertTrue(S09Crypto.fixedCheckMac(new byte[] {1, 2}, new byte[] {1, 2}), "Constant-time compare");
    }

    private static void auth() {
        S10AuthAndAccess.User ali = new S10AuthAndAccess.User("ali", Set.of("USER"));
        Map<String, S10AuthAndAccess.Document> docs = Map.of("d1", new S10AuthAndAccess.Document("d1", "sara", "secret"));
        Check.assertEquals("secret", S10AuthAndAccess.vulnerableGetDocument(ali, "d1", docs).content(), "IDOR leaks");
        Check.assertThrows(SecurityException.class, () -> S10AuthAndAccess.fixedGetDocument(ali, "d1", docs), "Ownership enforced");
        Map<String, Object> accounts = new HashMap<>(Map.of("acc", 1));
        Check.assertThrows(SecurityException.class, () -> S10AuthAndAccess.fixedDeleteAccount(ali, "acc", accounts),
                "Missing authorization fixed");
        Check.assertTrue(S10AuthAndAccess.vulnerableCanApprove(Map.of("isAdmin", "true")), "Client flag trusted");
        Check.assertFalse(S10AuthAndAccess.fixedCanApprove(ali), "Server-side role used");
        Check.assertThrows(SecurityException.class, () -> S10AuthAndAccess.fixedResetAllPasswords(null, true),
                "Authentication required");

        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        S10AuthAndAccess.LoginThrottle throttle = new S10AuthAndAccess.LoginThrottle(Clock.fixed(now, ZoneOffset.UTC));
        for (int i = 0; i < 5; i++) {
            throttle.recordFailure("ali");
        }
        Check.assertFalse(throttle.allowed("ali"), "Locked after 5 failures");
        Check.assertTrue(throttle.allowed("sara"), "Other accounts unaffected");

        S10AuthAndAccess.Sessions sessions = new S10AuthAndAccess.Sessions();
        Check.assertEquals("planted", sessions.vulnerableLogin("planted", "ali"), "Fixation keeps attacker's id");
        Check.assertFalse("planted".equals(sessions.fixedLogin("planted", "ali")), "Fresh session id issued");
        Check.assertFalse(S10AuthAndAccess.fixedPasswordOk("password1234", Set.of("password1234")), "Breached password rejected");
        Check.assertTrue(S10AuthAndAccess.vulnerablePasswordOk("1234"), "Weak password accepted by vulnerable rule");

        S10AuthAndAccess.Profile p1 = new S10AuthAndAccess.Profile();
        S10AuthAndAccess.vulnerableUpdate(p1, Map.of("displayName", "x", "role", "ADMIN"));
        Check.assertEquals("ADMIN", p1.role(), "Mass assignment escalates");
        S10AuthAndAccess.Profile p2 = new S10AuthAndAccess.Profile();
        S10AuthAndAccess.fixedUpdate(p2, Map.of("displayName", "x", "role", "ADMIN"));
        Check.assertEquals("USER", p2.role(), "Allow-listed binding ignores role");
    }

    private static void web() throws Exception {
        Check.assertTrue(S11Web.vulnerableGreetingHtml("<script>x</script>").contains("<script>"), "XSS reflected");
        Check.assertEquals("<p>Hello, &lt;script&gt;x&lt;/script&gt;</p>", S11Web.fixedGreetingHtml("<script>x</script>"),
                "XSS encoded");
        Check.assertTrue(S11Web.vulnerableTransfer("ali", Map.of()), "CSRF: cookie alone is enough");
        Check.assertFalse(S11Web.fixedTransfer("ali", "tok", Map.of("csrf", "bad")), "CSRF token mismatch rejected");
        Check.assertTrue(S11Web.fixedTransfer("ali", "tok", Map.of("csrf", "tok")), "CSRF token match accepted");
        Check.assertThrows(SecurityException.class,
                () -> S11Web.fixedFetchTarget("http://169.254.169.254/latest/meta-data", Set.of("images.example.org")),
                "SSRF to metadata refused");
        S11Web.Response r = new S11Web.Response();
        S11Web.fixedRedirect(r, "//evil.example");
        Check.assertEquals("/", r.headers.get("Location"), "Open redirect refused");
        S11Web.fixedRedirect(r, "/account");
        Check.assertEquals("/account", r.headers.get("Location"), "Local redirect allowed");
        S11Web.fixedSetLanguage(r, "en\r\nSet-Cookie: x=1");
        Check.assertEquals("en", r.headers.get("Content-Language"), "Header injection blocked");
        S11Web.Response cors = new S11Web.Response();
        S11Web.fixedCors(cors, "https://evil.example", Set.of("https://app.example"));
        Check.assertFalse(cors.headers.containsKey("Access-Control-Allow-Origin"), "Untrusted origin not allowed");
        S11Web.Response cookie = new S11Web.Response();
        S11Web.fixedSetSession(cookie, "abc");
        Check.assertTrue(cookie.headers.get("Set-Cookie").contains("HttpOnly")
                && cookie.headers.get("Set-Cookie").contains("Secure"), "Cookie flags set");
        S11Web.Response h = new S11Web.Response();
        S11Web.fixedHeaders(h);
        Check.assertTrue(h.headers.get("Content-Security-Policy").contains("frame-ancestors 'none'"), "Framing forbidden");
    }

    private static void logging() throws Exception {
        Check.assertTrue(S12LoggingAndExposure.vulnerableLoginLine("x\nINFO: admin ok").contains("\n"), "Log forging possible");
        Check.assertFalse(S12LoggingAndExposure.fixedLoginLine("x\nINFO: admin ok").contains("\n"), "Newlines neutralised");
        Check.assertTrue(S12LoggingAndExposure.vulnerableRequestLog(Map.of("password", "pw")).contains("pw"), "Secret logged");
        Check.assertFalse(S12LoggingAndExposure.fixedRequestLog(Map.of("password", "pw")).contains("pw"), "Secret masked");
        Check.assertTrue(new S12LoggingAndExposure.VulnerableCredentials("u", "KEY").toString().contains("KEY"),
                "record toString leaks");
        Check.assertFalse(new S12LoggingAndExposure.FixedCredentials("u", "KEY").toString().contains("KEY"), "redacted");
        Check.assertTrue(S12LoggingAndExposure.vulnerableInterpolatingLog("${env:DB_PASSWORD}", Map.of("DB_PASSWORD", "hunter2"))
                .contains("hunter2"), "Lookup in message expands secrets");
        Check.assertEquals("user agent: ${env:DB_PASSWORD}", S12LoggingAndExposure.fixedLog("${env:DB_PASSWORD}"),
                "Message is data only");
        char[] pw = "correct horse".toCharArray();
        String stored = S09Crypto.fixedHashPassword("correct horse".toCharArray());
        Check.assertTrue(S12LoggingAndExposure.fixedCheck(pw, stored), "char[] password checked");
        Check.assertEquals('\0', pw[0], "char[] wiped after use");
    }

    private static void config() throws Exception {
        Check.assertFalse(S13DependenciesAndConfig.fixedAccept("log4j-core", "2.14.1", Map.of("log4j-core", "2.17.1")),
                "Known-vulnerable version refused");
        Check.assertTrue(S13DependenciesAndConfig.fixedAccept("log4j-core", "2.24.0", Map.of("log4j-core", "2.17.1")),
                "Patched version accepted");
        byte[] plugin = "plugin bytes".getBytes(StandardCharsets.UTF_8);
        String sha = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(plugin));
        Check.assertEquals(plugin.length,
                S13DependenciesAndConfig.fixedLoadPlugin(new ByteArrayInputStream(plugin), sha).length, "Integrity OK");
        Check.assertThrows(SecurityException.class, () -> S13DependenciesAndConfig.fixedLoadPlugin(
                new ByteArrayInputStream("tampered".getBytes(StandardCharsets.UTF_8)), sha), "Tampered download refused");
        Check.assertTrue(S13DependenciesAndConfig.vulnerableHandle(Map.of("debug", "1"), Map.of("db", "pw")).contains("pw"),
                "Debug switch leaks config");
        Check.assertTrue(S13DependenciesAndConfig.FixedServerConfig.defaults().tls(), "Secure defaults");
        Check.assertTrue(S13DependenciesAndConfig.vulnerableIsAdmin(Map.of("USER", "admin")), "Env var trusted");
        Check.assertFalse(S13DependenciesAndConfig.fixedIsAdmin(null), "No principal, no admin");
    }
}
