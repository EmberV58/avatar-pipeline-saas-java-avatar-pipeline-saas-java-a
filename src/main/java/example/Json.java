package example;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Minimal JSON reader for API response envelopes. */
final class Json {
    private final String text;
    private int pos;
    private Json(String text) { this.text = text; }

    static Object parse(String text) throws IOException {
        Json reader = new Json(text);
        Object value = reader.value();
        reader.space();
        if (reader.pos != text.length()) throw new IOException("Trailing JSON content");
        return value;
    }

    private void space() { while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++; }
    private boolean take(char c) {
        space();
        if (pos < text.length() && text.charAt(pos) == c) { pos++; return true; }
        return false;
    }
    private void require(char c) throws IOException { if (!take(c)) throw new IOException("Expected JSON " + c); }
    private Object value() throws IOException {
        space();
        if (pos >= text.length()) throw new IOException("Incomplete JSON");
        char c = text.charAt(pos);
        if (c == '"') return string();
        if (take('{')) {
            Map<String, Object> result = new LinkedHashMap<>();
            if (take('}')) return result;
            do { space(); String key = string(); require(':'); result.put(key, value()); } while (take(','));
            require('}'); return result;
        }
        if (take('[')) {
            var result = new ArrayList<Object>();
            if (take(']')) return result;
            do { result.add(value()); } while (take(','));
            require(']'); return result;
        }
        for (String literal : new String[]{"true", "false", "null"}) {
            if (text.startsWith(literal, pos)) {
                pos += literal.length();
                return literal.equals("null") ? null : Boolean.valueOf(literal);
            }
        }
        int start = pos;
        while (pos < text.length() && "-+0123456789.eE".indexOf(text.charAt(pos)) >= 0) pos++;
        String number = text.substring(start, pos);
        if (!number.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) throw new IOException("Invalid JSON value");
        return new java.math.BigDecimal(number);
    }
    private String string() throws IOException {
        require('"');
        StringBuilder result = new StringBuilder();
        while (pos < text.length()) {
            char c = text.charAt(pos++);
            if (c == '"') return result.toString();
            if (c < 32) throw new IOException("Invalid JSON string");
            if (c == '\\') {
                if (pos == text.length()) throw new IOException("Incomplete JSON escape");
                c = text.charAt(pos++);
                switch (c) {
                    case '"': case '\\': case '/': result.append(c); break;
                    case 'b': result.append('\b'); break;
                    case 'f': result.append('\f'); break;
                    case 'n': result.append('\n'); break;
                    case 'r': result.append('\r'); break;
                    case 't': result.append('\t'); break;
                    case 'u':
                        if (pos + 4 > text.length()) throw new IOException("Incomplete Unicode escape");
                        try { result.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16)); }
                        catch (NumberFormatException e) { throw new IOException("Invalid Unicode escape", e); }
                        pos += 4; break;
                    default: throw new IOException("Invalid JSON escape");
                }
            } else result.append(c);
        }
        throw new IOException("Unterminated JSON string");
    }
}
