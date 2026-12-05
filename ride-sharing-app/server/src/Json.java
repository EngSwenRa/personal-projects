import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tiny hand-written JSON helper (JDK only, no libraries).
 *
 * Writing: JsonBuilder-style helpers that build objects and arrays as text.
 * Reading: a small recursive-descent parser that turns request bodies into
 * Map / List / String / Double / Boolean / null.
 */
public final class Json {

    private Json() {}

    // =====================================================================
    // Writing
    // =====================================================================

    /** Returns s as a quoted JSON string with every special character escaped. */
    public static String quote(String s) {
        if (s == null)
            return "null";
        StringBuilder out = new StringBuilder(s.length() + 2);
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n");  break;
                case '\r': out.append("\\r");  break;
                case '\t': out.append("\\t");  break;
                case '\b': out.append("\\b");  break;
                case '\f': out.append("\\f");  break;
                default:
                    if (c < 0x20 || c == ' ' || c == ' ')
                        out.append(String.format("\\u%04x", (int) c)); // other control chars
                    else
                        out.append(c);
            }
        }
        return out.append('"').toString();
    }

    /** Builds one JSON object, field by field, in insertion order. */
    public static final class Obj {
        private final StringBuilder sb = new StringBuilder("{");
        private boolean first = true;

        private Obj key(String name) {
            if (!first)
                sb.append(',');
            first = false;
            sb.append(quote(name)).append(':');
            return this;
        }

        public Obj put(String name, String value) { key(name).sb.append(quote(value)); return this; }
        public Obj put(String name, int value)    { key(name).sb.append(value); return this; }
        public Obj put(String name, boolean value){ key(name).sb.append(value); return this; }

        /** Adds a value that is already valid JSON text (an object or array). */
        public Obj putRaw(String name, String json) { key(name).sb.append(json); return this; }

        @Override
        public String toString() { return sb.toString() + "}"; }
    }

    /** Joins already-encoded JSON values into a JSON array. */
    public static String array(List<String> items) {
        return "[" + String.join(",", items) + "]";
    }

    /** Shortcut for an error body: {"error": message}. */
    public static String error(String message) {
        return new Obj().put("error", message).toString();
    }

    // =====================================================================
    // Reading
    // =====================================================================

    /** Parses a JSON text. Throws IllegalArgumentException on bad syntax. */
    public static Object parse(String text) {
        Parser p = new Parser(text);
        p.skipSpaces();
        Object value = p.readValue();
        p.skipSpaces();
        if (p.pos != text.length())
            throw p.fail("unexpected text after the JSON value");
        return value;
    }

    /** Recursive-descent parser state: the text and the current position. */
    private static final class Parser {
        final String s;
        int pos = 0;

        Parser(String s) { this.s = s; }

        IllegalArgumentException fail(String why) {
            return new IllegalArgumentException("Invalid JSON: " + why + " at position " + pos);
        }

        void skipSpaces() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos)))
                pos++;
        }

        char peek() {
            if (pos >= s.length())
                throw fail("unexpected end");
            return s.charAt(pos);
        }

        void expect(char c) {
            if (peek() != c)
                throw fail("expected '" + c + "'");
            pos++;
        }

        Object readValue() {
            char c = peek();
            if (c == '{') return readObject();
            if (c == '[') return readArray();
            if (c == '"') return readString();
            if (s.startsWith("true", pos))  { pos += 4; return Boolean.TRUE; }
            if (s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            if (s.startsWith("null", pos))  { pos += 4; return null; }
            if (c == '-' || (c >= '0' && c <= '9')) return readNumber();
            throw fail("unexpected character '" + c + "'");
        }

        Map<String, Object> readObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            expect('{');
            skipSpaces();
            if (peek() == '}') { pos++; return map; }
            while (true) {
                skipSpaces();
                String key = readString();
                skipSpaces();
                expect(':');
                skipSpaces();
                map.put(key, readValue());
                skipSpaces();
                if (peek() == ',') { pos++; continue; }
                expect('}');
                return map;
            }
        }

        List<Object> readArray() {
            List<Object> list = new ArrayList<>();
            expect('[');
            skipSpaces();
            if (peek() == ']') { pos++; return list; }
            while (true) {
                skipSpaces();
                list.add(readValue());
                skipSpaces();
                if (peek() == ',') { pos++; continue; }
                expect(']');
                return list;
            }
        }

        String readString() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (true) {
                char c = peek();
                pos++;
                if (c == '"')
                    return out.toString();
                if (c != '\\') { out.append(c); continue; }
                char e = peek();
                pos++;
                switch (e) {
                    case '"':  out.append('"');  break;
                    case '\\': out.append('\\'); break;
                    case '/':  out.append('/');  break;
                    case 'n':  out.append('\n'); break;
                    case 'r':  out.append('\r'); break;
                    case 't':  out.append('\t'); break;
                    case 'b':  out.append('\b'); break;
                    case 'f':  out.append('\f'); break;
                    case 'u':
                        if (pos + 4 > s.length())
                            throw fail("short \\u escape");
                        try {
                            out.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw fail("bad \\u escape");
                        }
                        pos += 4;
                        break;
                    default:
                        throw fail("bad escape '\\" + e + "'");
                }
            }
        }

        Double readNumber() {
            int start = pos;
            while (pos < s.length() && "+-0123456789.eE".indexOf(s.charAt(pos)) >= 0)
                pos++;
            try {
                return Double.parseDouble(s.substring(start, pos));
            } catch (NumberFormatException ex) {
                throw fail("bad number");
            }
        }
    }
}
