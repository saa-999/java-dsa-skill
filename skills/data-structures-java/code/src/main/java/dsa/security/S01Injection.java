package dsa.security;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.namespace.QName;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * S01 — Injection and input handling. Each weakness is a pair: {@code vulnerableX} shows the mistake, {@code fixedX}
 * the correction. Explanations: references/security/01-injection-and-input.md.
 *
 * <p>The root cause of every injection: untrusted data is mixed into something that is later <i>interpreted</i>
 * (SQL, a shell, XML, a path, a template) without keeping data and code apart.
 */
public final class S01Injection {

    private S01Injection() { }

    // S01-01 SQL injection (CWE-89, CERT IDS00-J) --------------------------------------------------------------

    /** VULNERABLE: name = "x' OR '1'='1" returns every row; "x'; DROP TABLE users; --" may destroy data. */
    public static ResultSet vulnerableFindUser(Connection db, String name) throws SQLException {
        Statement st = db.createStatement();
        return st.executeQuery("SELECT id, name FROM users WHERE name = '" + name + "'");
    }

    /** FIXED: a parameterised query sends the value separately from the SQL text; it can never change the query. */
    public static ResultSet fixedFindUser(Connection db, String name) throws SQLException {
        PreparedStatement ps = db.prepareStatement("SELECT id, name FROM users WHERE name = ?");
        ps.setString(1, name);
        return ps.executeQuery(); // caller closes ps/rs with try-with-resources
    }

    /** FIXED (identifiers cannot be parameters): map user choices to a fixed allow-list of column names. */
    public static String fixedOrderByClause(String userChoice) {
        Map<String, String> allowed = Map.of("name", "name", "date", "created_at");
        String column = allowed.get(userChoice);
        if (column == null) {
            throw new IllegalArgumentException("unknown sort column");
        }
        return " ORDER BY " + column;
    }

    // S01-02 OS command injection (CWE-78, CERT IDS07-J) -------------------------------------------------------

    /** VULNERABLE: host = "8.8.8.8; rm -rf ~" runs a second command because the shell interprets ';'. */
    public static Process vulnerablePing(String host) throws IOException {
        return Runtime.getRuntime().exec(new String[] {"sh", "-c", "ping -c 1 " + host});
    }

    private static final Pattern HOSTNAME = Pattern.compile("[A-Za-z0-9.-]{1,253}");

    /** FIXED: no shell; arguments passed as a list; strict allow-list validation of the value. */
    public static ProcessBuilder fixedPing(String host) {
        if (host == null || !HOSTNAME.matcher(host).matches() || host.startsWith("-")) {
            throw new IllegalArgumentException("invalid host"); // leading '-' would be read as an option
        }
        return new ProcessBuilder(List.of("ping", "-c", "1", host)); // caller starts it; prefer a Java API when one exists
    }

    // S01-03 LDAP injection (CWE-90) ----------------------------------------------------------------------------

    /** VULNERABLE: user = "*)(uid=*))(|(uid=*" turns the filter into "match everyone". */
    public static String vulnerableLdapFilter(String user) {
        return "(&(uid=" + user + ")(objectClass=person))";
    }

    /** FIXED: escape the RFC 4515 special characters so the value is always a literal. */
    public static String fixedLdapFilter(String user) {
        StringBuilder sb = new StringBuilder();
        for (char c : user.toCharArray()) {
            switch (c) {
                case '\\' -> sb.append("\\5c");
                case '*' -> sb.append("\\2a");
                case '(' -> sb.append("\\28");
                case ')' -> sb.append("\\29");
                case '\0' -> sb.append("\\00");
                default -> sb.append(c);
            }
        }
        return "(&(uid=" + sb + ")(objectClass=person))";
    }

    // S01-04 XPath injection (CWE-643) --------------------------------------------------------------------------

    /** VULNERABLE: name = "' or '1'='1" selects every user node. */
    public static NodeList vulnerableXPath(Document doc, String name) throws XPathExpressionException {
        XPath xp = XPathFactory.newInstance().newXPath();
        return (NodeList) xp.evaluate("//user[name='" + name + "']", doc, XPathConstants.NODESET);
    }

    /** FIXED: bind the value as an XPath variable; the expression text is constant. */
    public static NodeList fixedXPath(Document doc, String name) throws XPathExpressionException {
        XPath xp = XPathFactory.newInstance().newXPath();
        xp.setXPathVariableResolver((QName q) -> "name".equals(q.getLocalPart()) ? name : null);
        return (NodeList) xp.evaluate("//user[name=$name]", doc, XPathConstants.NODESET);
    }

    // S01-05 XXE (CWE-611, CERT IDS17-J) and S01-06 entity expansion "billion laughs" (CWE-776) -------------------

    /** VULNERABLE: the default factory resolves external entities (file:///etc/passwd, internal URLs) and expands entities. */
    public static Document vulnerableParse(String xml) throws ParserConfigurationException, IOException, SAXException {
        DocumentBuilder b = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        return b.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    /** FIXED: forbid DOCTYPE entirely (stops XXE and entity bombs), plus secure processing limits. */
    public static Document fixedParse(String xml) throws ParserConfigurationException, IOException, SAXException {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() { // throw instead of printing to stderr
            @Override
            public void fatalError(org.xml.sax.SAXParseException e) throws SAXException {
                throw e;
            }

            @Override
            public void error(org.xml.sax.SAXParseException e) throws SAXException {
                throw e;
            }
        });
        return b.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    // S01-07 XML injection (CWE-91, CERT IDS16-J) ---------------------------------------------------------------

    /** VULNERABLE: qty = "1</qty><price>0</price><qty>1" injects a new price element. */
    public static String vulnerableOrderXml(String item, String qty) {
        return "<order><item>" + item + "</item><qty>" + qty + "</qty><price>100</price></order>";
    }

    /** FIXED: build XML with the DOM API (it escapes text nodes) and validate the quantity's type. */
    public static Document fixedOrderXml(String item, String qty) throws ParserConfigurationException {
        int q = Integer.parseInt(qty); // a quantity is a number: parse it, do not pass text through
        if (q <= 0 || q > 1_000) {
            throw new IllegalArgumentException("quantity out of range");
        }
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element order = doc.createElement("order");
        doc.appendChild(order);
        Element i = doc.createElement("item");
        i.setTextContent(item);
        order.appendChild(i);
        Element qe = doc.createElement("qty");
        qe.setTextContent(Integer.toString(q));
        order.appendChild(qe);
        return doc;
    }

    // S01-08 Path traversal (CWE-22, CERT FIO16-J) --------------------------------------------------------------

    /** VULNERABLE: name = "../../etc/passwd" escapes the upload directory. */
    public static File vulnerableResolve(File baseDir, String name) {
        return new File(baseDir, name);
    }

    /** FIXED: canonicalise (normalize) first, then check the result is still inside the base directory. */
    public static Path fixedResolve(Path baseDir, String name) {
        Path base = baseDir.toAbsolutePath().normalize();
        Path target = base.resolve(name).normalize();
        if (!target.startsWith(base)) { // Path.startsWith compares path elements, not raw string prefixes
            throw new SecurityException("path escapes base directory");
        }
        return target; // for existing files also compare toRealPath() to defeat symlinks (see S08-07)
    }

    // S01-09 Format string injection (CWE-134, CERT IDS06-J) ----------------------------------------------------

    /** VULNERABLE: user text used as the format: "%s%s%s" throws; "%1$tY" reads arguments meant to stay hidden. */
    public static String vulnerableGreeting(String userText, Object secretArg) {
        return String.format(userText, secretArg);
    }

    /** FIXED: the format string is constant; user text is only an argument. */
    public static String fixedGreeting(String userText) {
        return String.format(Locale.ROOT, "Hello, %s", userText);
    }

    // S01-10 ReDoS: catastrophic backtracking (CWE-1333) --------------------------------------------------------

    /**
     * VULNERABLE: nested quantifiers plus a backreference. Rejecting "aaaaaaaaaaaaaaaaaaaaaa!" (22 a's) takes over a
     * second and doubles with each extra 'a'. Since JDK 9 the engine memoizes many simple group loops, so the textbook
     * "^(a+)+$" is fast on modern JDKs — but backreferences disable that optimisation, older JDKs and other engines
     * (JavaScript, Python, many libraries) still explode on the textbook forms, and regexes travel between systems.
     */
    public static final Pattern VULNERABLE_REGEX = Pattern.compile("^((a+)\\2?)+$");

    /** FIXED: an equivalent pattern (it matches the same strings) without nesting, plus an input length limit. */
    public static final Pattern FIXED_REGEX = Pattern.compile("^a+$");

    public static boolean fixedMatches(String input) {
        return input.length() <= 1_000 && FIXED_REGEX.matcher(input).matches();
    }

    // S01-11 Regex injection (CWE-20, CERT IDS08-J) -------------------------------------------------------------

    /** VULNERABLE: the search term becomes regex syntax: ".*" matches everything, "(a+)+b" is a ReDoS payload. */
    public static boolean vulnerableContains(String text, String term) {
        return Pattern.compile(term).matcher(text).find();
    }

    /** FIXED: quote the term so it is matched literally (or use String.contains). */
    public static boolean fixedContains(String text, String term) {
        return Pattern.compile(Pattern.quote(term)).matcher(text).find();
    }

    // S01-12 Unsafe reflection (CWE-470) ------------------------------------------------------------------------

    /** VULNERABLE: the attacker picks any class on the classpath to instantiate (gadgets, side effects in constructors). */
    public static Object vulnerableCreateHandler(String className) throws ReflectiveOperationException {
        return Class.forName(className).getDeclaredConstructor().newInstance();
    }

    /** FIXED: map user-visible names to known factories; unknown names are rejected. */
    public static Object fixedCreateHandler(String kind) {
        Map<String, Supplier<Object>> allowed = Map.of(
                "csv", StringBuilder::new,      // stand-ins for real handler classes
                "json", java.util.ArrayList::new);
        Supplier<Object> factory = allowed.get(kind);
        if (factory == null) {
            throw new IllegalArgumentException("unknown handler");
        }
        return factory.get();
    }

    // S01-13 Template / expression injection (CWE-1336, CWE-94) -------------------------------------------------

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([a-zA-Z.]+)}");

    /** A toy template engine whose placeholders can read any value in the context (like EL/SpEL/OGNL). */
    static String render(String template, Map<String, String> context) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement(context.getOrDefault(m.group(1), "")));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** VULNERABLE: user text is concatenated into the template, so "${secret.apiKey}" in a name leaks the key. */
    public static String vulnerableWelcome(String userName, Map<String, String> context) {
        return render("Welcome " + userName + "!", context);
    }

    /** FIXED: the template is constant; user data enters only as a value, never as template syntax. */
    public static String fixedWelcome(String userName) {
        return render("Welcome ${user.name}!", Map.of("user.name", userName));
    }

    // S01-14 Validate before canonicalise (CWE-180, CERT IDS01-J, IDS11-J) --------------------------------------

    /** VULNERABLE: "＜script＞" (full-width brackets) passes the check, then NFKC turns it into "<script>". */
    public static String vulnerableSanitize(String input) {
        if (input.contains("<script>")) {
            throw new IllegalArgumentException("blocked");
        }
        return Normalizer.normalize(input, Normalizer.Form.NFKC);
    }

    /** FIXED: normalise first, validate the normalised value, use only the normalised value. */
    public static String fixedSanitize(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFKC);
        if (normalized.contains("<") || normalized.contains(">")) { // allow-list would be stronger still
            throw new IllegalArgumentException("blocked");
        }
        return normalized;
    }

    // S01-15 CSV / formula injection (CWE-1236) -----------------------------------------------------------------

    /** VULNERABLE: a cell "=HYPERLINK(\"http://evil\",\"click\")" becomes a live formula when opened in a spreadsheet. */
    public static String vulnerableCsvCell(String value) {
        return value;
    }

    /** FIXED: prefix cells starting with = + - @ tab or CR with a quote, and quote the whole cell (OWASP guidance). */
    public static String fixedCsvCell(String value) {
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
