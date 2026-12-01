package com.marvelhotel.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Just enough JSON for the REST API: serialize flat maps, parse flat objects
 * (string / number / boolean / null values). Keeping it dependency-free means
 * the API runs on a bare JDK.
 */
public final class Json {

    private Json() {
    }

    public static String escape(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    public static String stringify(Map<String, ?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, ?> e : map.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append(escape(e.getKey())).append(':').append(value(e.getValue()));
        }
        return sb.append('}').toString();
    }

    public static String value(Object v) {
        if (v == null) {
            return "null";
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v.toString();
        }
        if (v instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, ?> m = (Map<String, ?>) v;
            return stringify(m);
        }
        if (v instanceof Iterable) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : (Iterable<?>) v) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(value(item));
            }
            return sb.append(']').toString();
        }
        return escape(String.valueOf(v));
    }

    /** Parses a flat JSON object into a map. Throws IllegalArgumentException on bad input. */
    public static Map<String, Object> parseObject(String body) {
        Map<String, Object> out = new LinkedHashMap<>();
        String s = body == null ? "" : body.trim();
        if (s.isEmpty()) {
            return out;
        }
        if (!s.startsWith("{") || !s.endsWith("}")) {
            throw new IllegalArgumentException("Expected a JSON object.");
        }
        int[] i = {1};
        while (i[0] < s.length() - 1) {
            skipWs(s, i);
            if (s.charAt(i[0]) == '}') {
                break;
            }
            String key = parseString(s, i);
            skipWs(s, i);
            expect(s, i, ':');
            skipWs(s, i);
            out.put(key, parseValue(s, i));
            skipWs(s, i);
            if (i[0] < s.length() && s.charAt(i[0]) == ',') {
                i[0]++;
            }
        }
        return out;
    }

    private static Object parseValue(String s, int[] i) {
        char c = s.charAt(i[0]);
        if (c == '"') {
            return parseString(s, i);
        }
        if (s.startsWith("true", i[0])) {
            i[0] += 4;
            return Boolean.TRUE;
        }
        if (s.startsWith("false", i[0])) {
            i[0] += 5;
            return Boolean.FALSE;
        }
        if (s.startsWith("null", i[0])) {
            i[0] += 4;
            return null;
        }
        int start = i[0];
        while (i[0] < s.length() && "-0123456789.".indexOf(s.charAt(i[0])) >= 0) {
            i[0]++;
        }
        String num = s.substring(start, i[0]);
        try {
            return num.contains(".") ? (Object) Double.parseDouble(num)
                                     : (Object) Long.parseLong(num);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Bad number: " + num);
        }
    }

    private static String parseString(String s, int[] i) {
        expect(s, i, '"');
        StringBuilder sb = new StringBuilder();
        while (i[0] < s.length()) {
            char c = s.charAt(i[0]++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && i[0] < s.length()) {
                char e = s.charAt(i[0]++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    default: sb.append(e);
                }
            } else {
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("Unterminated string.");
    }

    private static void expect(String s, int[] i, char c) {
        if (i[0] >= s.length() || s.charAt(i[0]) != c) {
            throw new IllegalArgumentException("Expected '" + c + "'.");
        }
        i[0]++;
    }

    private static void skipWs(String s, int[] i) {
        while (i[0] < s.length() && Character.isWhitespace(s.charAt(i[0]))) {
            i[0]++;
        }
    }
}
