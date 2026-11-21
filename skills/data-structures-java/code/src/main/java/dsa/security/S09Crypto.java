package dsa.security;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Random;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * S09 — Cryptography and randomness (OWASP A04:2025 Cryptographic Failures). Explanations:
 * references/security/09-crypto-and-randomness.md.
 *
 * <p>Rule zero: never invent cryptography. Use vetted primitives with safe parameters, or a high-level library.
 */
public final class S09Crypto {

    private S09Crypto() { }

    private static final SecureRandom RNG = new SecureRandom();

    // S09-01 Non-cryptographic random for secrets (CWE-338, CERT MSC02-J) ---------------------------------------

    /** VULNERABLE: java.util.Random is a 48-bit LCG; after observing a few outputs an attacker can predict the rest. */
    public static String vulnerableResetToken() {
        return Long.toHexString(new Random().nextLong());
    }

    /** FIXED: SecureRandom, enough entropy (≥128 bits), URL-safe encoding. */
    public static String fixedResetToken() {
        byte[] b = new byte[32];
        RNG.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    // S09-02 Predictable seed (CWE-337) -------------------------------------------------------------------------

    /** VULNERABLE: seeding with the time — an attacker who knows roughly when the token was made can try every seed. */
    public static int vulnerablePin() {
        return new Random(System.currentTimeMillis()).nextInt(1_000_000);
    }

    /** FIXED: let SecureRandom seed itself from the OS; never set a seed for security values. */
    public static int fixedPin() {
        return RNG.nextInt(1_000_000);
    }

    // S09-03 Fast hash for passwords (CWE-916, CWE-328) and S09-04 no salt (CWE-759) -----------------------------

    /** VULNERABLE: unsalted SHA-256 — identical passwords give identical hashes; GPUs try billions per second. */
    public static String vulnerableHashPassword(String password) throws NoSuchAlgorithmException {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(d);
    }

    /**
     * FIXED: a slow, salted key-derivation function. PBKDF2-HMAC-SHA256 ships with the JDK (OWASP currently recommends
     * at least 600,000 iterations for it); Argon2id or bcrypt from a vetted library are preferred where available.
     * Stored format: iterations:salt:hash.
     */
    public static String fixedHashPassword(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RNG.nextBytes(salt); // unique per password: defeats precomputed tables and reveals nothing about reuse
        int iterations = 600_000;
        byte[] hash = pbkdf2(password, salt, iterations);
        return iterations + ":" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean fixedVerifyPassword(char[] password, String stored) throws GeneralSecurityException {
        String[] parts = stored.split(":");
        int iterations = Integer.parseInt(parts[0]);
        byte[] salt = Base64.getDecoder().decode(parts[1]);
        byte[] expected = Base64.getDecoder().decode(parts[2]);
        return MessageDigest.isEqual(expected, pbkdf2(password, salt, iterations)); // constant time (S09-08)
    }

    static byte[] pbkdf2(char[] password, byte[] salt, int iterations) throws GeneralSecurityException {
        KeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }

    // S09-05 Broken algorithm or mode (CWE-327) -----------------------------------------------------------------

    /** VULNERABLE: "AES" defaults to AES/ECB/PKCS5Padding — identical blocks encrypt identically (patterns leak), no integrity. */
    public static byte[] vulnerableEncrypt(SecretKey key, byte[] plain) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES");
        c.init(Cipher.ENCRYPT_MODE, key);
        return c.doFinal(plain);
    }

    /** FIXED: authenticated encryption (AES-GCM) with a fresh random 96-bit nonce per message, prepended to the output. */
    public static byte[] fixedEncrypt(SecretKey key, byte[] plain) throws GeneralSecurityException {
        byte[] iv = new byte[12];
        RNG.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        byte[] body = c.doFinal(plain);
        byte[] out = new byte[iv.length + body.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(body, 0, out, iv.length, body.length);
        return out;
    }

    public static byte[] fixedDecrypt(SecretKey key, byte[] message) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, message, 0, 12));
        return c.doFinal(message, 12, message.length - 12); // throws AEADBadTagException if tampered
    }

    // S09-06 Static or reused IV / nonce (CWE-329, CWE-323) -----------------------------------------------------

    private static final byte[] FIXED_ZERO_IV = new byte[12];

    /** VULNERABLE: reusing a GCM nonce with the same key reveals the XOR of plaintexts and breaks authentication. */
    public static byte[] vulnerableEncryptStaticIv(SecretKey key, byte[] plain) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, FIXED_ZERO_IV));
        return c.doFinal(plain);
    }
    // FIXED: fixedEncrypt above generates a new random nonce for every message.

    // S09-07 Hard-coded key (CWE-321, CERT MSC03-J) -------------------------------------------------------------

    /** VULNERABLE: anyone with the jar (or the Git history) has the key — decompiling takes seconds. */
    public static SecretKey vulnerableKey() {
        return new SecretKeySpec("0123456789abcdef".getBytes(StandardCharsets.US_ASCII), "AES");
    }

    /** FIXED: load from a secret manager / environment provided at deploy time; fail closed if missing. */
    public static SecretKey fixedKey(String base64FromSecretStore) {
        if (base64FromSecretStore == null || base64FromSecretStore.isBlank()) {
            throw new IllegalStateException("encryption key not configured");
        }
        byte[] k = Base64.getDecoder().decode(base64FromSecretStore);
        if (k.length != 32) {
            throw new IllegalStateException("AES-256 key must be 32 bytes");
        }
        return new SecretKeySpec(k, "AES");
    }

    // S09-08 Timing side channel in comparisons (CWE-208) -------------------------------------------------------

    /** VULNERABLE: equals stops at the first differing byte; response time reveals how many leading bytes match. */
    public static boolean vulnerableCheckMac(byte[] expected, byte[] given) {
        return new String(expected, StandardCharsets.ISO_8859_1).equals(new String(given, StandardCharsets.ISO_8859_1));
    }

    /** FIXED: MessageDigest.isEqual compares in time independent of where the bytes differ (Java 6u17+). */
    public static boolean fixedCheckMac(byte[] expected, byte[] given) {
        return MessageDigest.isEqual(expected, given);
    }

    // S09-09 Disabled certificate validation (CWE-295) ----------------------------------------------------------

    /** VULNERABLE: a trust manager that accepts every certificate — any network attacker can impersonate the server. */
    public static TrustManager[] vulnerableTrustAll() {
        return new TrustManager[] {new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) { }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) { }

            @Override
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        }};
    }
    // FIXED: use the default SSLContext / HttpClient (they validate chains and host names). For private CAs, add the
    // CA to a dedicated trust store — never disable checks. See fixedSecureSocket below for hostname verification.

    // S09-10 Cleartext transmission (CWE-319, CERT MSC00-J) -----------------------------------------------------

    /** VULNERABLE: credentials over a plain socket can be read and modified on the network. */
    public static Socket vulnerableConnect(String host, int port) throws IOException {
        return new Socket(host, port);
    }

    /** FIXED: TLS with hostname verification enabled on the socket. */
    public static SSLSocket fixedSecureSocket(String host, int port) throws IOException {
        SSLSocket s = (SSLSocket) SSLSocketFactory.getDefault().createSocket(host, port);
        javax.net.ssl.SSLParameters params = s.getSSLParameters();
        params.setEndpointIdentificationAlgorithm("HTTPS"); // without this, raw SSLSockets do not check the host name
        s.setSSLParameters(params);
        return s;
    }
}
