/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Locale;
import java.util.Objects;

public final class JsBuilder {

    private final StringBuilder out = new StringBuilder();

    public JsBuilder line(String text) {
        out.append(text).append('\n');
        return this;
    }

    public JsBuilder append(String text) {
        out.append(text);
        return this;
    }

    public String build() {
        return out.toString();
    }

    public static String string(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public static String identifier(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isEmpty() || !isIdentifierStart(name.charAt(0))) {
            throw new IllegalArgumentException("Invalid JS identifier: " + name);
        }
        for (int i = 1; i < name.length(); i++) {
            if (!isIdentifierPart(name.charAt(i))) {
                throw new IllegalArgumentException("Invalid JS identifier: " + name);
            }
        }
        return name;
    }

    public static String number(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("Non-finite JS number: " + value);
        }
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return String.format(Locale.ROOT, "%s", Double.valueOf(value));
    }

    public static String bool(boolean value) {
        return value ? "true" : "false";
    }

    public static String stringArray(java.util.List<String> values) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.append(',');
            out.append(string(values.get(i)));
        }
        return out.append(']').toString();
    }

    public static String value(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) return string(s);
        if (value instanceof Boolean b) return bool(b);
        if (value instanceof Number n) return number(n.doubleValue());
        if (value instanceof java.util.List<?> list) return arrayLiteral(list);
        if (value instanceof java.util.Map<?, ?> map) return objectLiteral(map);
        throw new IllegalArgumentException("Unsupported JS value type: " + value.getClass().getName());
    }

    public static String arrayLiteral(java.util.List<?> values) {
        Objects.requireNonNull(values, "values");
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.append(',');
            out.append(value(values.get(i)));
        }
        return out.append(']').toString();
    }

    public static String objectLiteral(java.util.Map<?, ?> properties) {
        Objects.requireNonNull(properties, "properties");
        StringBuilder out = new StringBuilder("{");
        boolean first = true;
        for (java.util.Map.Entry<?, ?> entry : properties.entrySet()) {
            if (!first) out.append(',');
            first = false;
            out.append(string(String.valueOf(entry.getKey()))).append(':').append(value(entry.getValue()));
        }
        return out.append('}').toString();
    }

    private static boolean isIdentifierStart(char c) {
        return Character.isLetter(c) || c == '_' || c == '$';
    }

    private static boolean isIdentifierPart(char c) {
        return isIdentifierStart(c) || Character.isDigit(c);
    }
}
