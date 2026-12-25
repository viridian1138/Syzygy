/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.syzygy.core.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal hand-written JSON parser.
 *
 * <p>Supports objects, arrays, strings, numbers, booleans, and null.</p>
 */
public final class Json {

    private Json() {
        // utility class
    }

    /**
     * Parses a JSON document.
     *
     * @param text JSON text
     * @return parsed value (Map, List, String, Number, Boolean, or null)
     * @throws JsonException if the input is malformed
     */
    public static Object parse(String text) {
        if (text == null) {
            throw new JsonException("JSON input must not be null");
        }
        Parser parser = new Parser(text);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.isEnd()) {
            throw parser.error("Trailing garbage after JSON value");
        }
        return value;
    }

    /**
     * Parses and requires a JSON object at the root.
     *
     * @param text JSON text
     * @return root object
     * @throws JsonException if the input is malformed or not an object
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (!(value instanceof Map)) {
            throw new JsonException("Expected JSON object at root");
        }
        return (Map<String, Object>) value;
    }

    private static final class Parser {
        private final String text;
        private int index;

        Parser(String text) {
            this.text = text;
            this.index = 0;
        }

        Object readValue() {
            skipWhitespace();
            if (isEnd()) {
                throw error("Unexpected end of JSON input");
            }
            char ch = text.charAt(index);
            if (ch == '{') {
                return readObject();
            }
            if (ch == '[') {
                return readArray();
            }
            if (ch == '"') {
                return readString();
            }
            if (ch == 't') {
                return readLiteral("true", Boolean.TRUE);
            }
            if (ch == 'f') {
                return readLiteral("false", Boolean.FALSE);
            }
            if (ch == 'n') {
                return readLiteral("null", null);
            }
            if (ch == '-' || (ch >= '0' && ch <= '9')) {
                return readNumber();
            }
            throw error("Unexpected character '" + ch + "'");
        }

        private Map<String, Object> readObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (consume('}')) {
                return map;
            }
            while (true) {
                skipWhitespace();
                if (isEnd() || text.charAt(index) != '"') {
                    throw error("Expected string object key");
                }
                String key = readString();
                skipWhitespace();
                expect(':');
                Object value = readValue();
                if (map.containsKey(key)) {
                    throw error("Duplicate object key '" + key + "'");
                }
                map.put(key, value);
                skipWhitespace();
                if (consume('}')) {
                    return map;
                }
                expect(',');
            }
        }

        private List<Object> readArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (consume(']')) {
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWhitespace();
                if (consume(']')) {
                    return list;
                }
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (!isEnd()) {
                char ch = text.charAt(index++);
                if (ch == '"') {
                    return out.toString();
                }
                if (ch == '\\') {
                    if (isEnd()) {
                        throw error("Unterminated string escape");
                    }
                    char esc = text.charAt(index++);
                    switch (esc) {
                        case '"':
                        case '\\':
                        case '/':
                            out.append(esc);
                            break;
                        case 'b':
                            out.append('\b');
                            break;
                        case 'f':
                            out.append('\f');
                            break;
                        case 'n':
                            out.append('\n');
                            break;
                        case 'r':
                            out.append('\r');
                            break;
                        case 't':
                            out.append('\t');
                            break;
                        case 'u':
                            out.append(readUnicodeEscape());
                            break;
                        default:
                            throw error("Invalid string escape '\\" + esc + "'");
                    }
                    continue;
                }
                if (ch < 0x20) {
                    throw error("Unescaped control character in string");
                }
                out.append(ch);
            }
            throw error("Unterminated string");
        }

        private char readUnicodeEscape() {
            if (index + 4 > text.length()) {
                throw error("Incomplete unicode escape");
            }
            int value = 0;
            for (int i = 0; i < 4; i++) {
                char ch = text.charAt(index + i);
                int digit = Character.digit(ch, 16);
                if (digit < 0) {
                    throw error("Invalid hex digit '" + ch + "' in unicode escape");
                }
                value = (value << 4) | digit;
            }
            index += 4;
            return (char) value;
        }

        private Number readNumber() {
            int start = index;
            if (consume('-')) {
                if (isEnd() || !isDigit(text.charAt(index))) {
                    throw error("Invalid number");
                }
            }
            if (consume('0')) {
                if (!isEnd() && isDigit(text.charAt(index))) {
                    throw error("Leading zero is not allowed in numbers");
                }
            } else {
                readDigits();
            }
            boolean decimal = false;
            if (consume('.')) {
                decimal = true;
                if (isEnd() || !isDigit(text.charAt(index))) {
                    throw error("Invalid decimal number");
                }
                readDigits();
            }
            if (!isEnd()) {
                char ch = text.charAt(index);
                if (ch == 'e' || ch == 'E') {
                    decimal = true;
                    index++;
                    if (!isEnd()) {
                        char sign = text.charAt(index);
                        if (sign == '+' || sign == '-') {
                            index++;
                        }
                    }
                    if (isEnd() || !isDigit(text.charAt(index))) {
                        throw error("Invalid exponent in number");
                    }
                    readDigits();
                }
            }
            String token = text.substring(start, index);
            try {
                if (decimal) {
                    return Double.valueOf(token);
                }
                long value = Long.parseLong(token);
                if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
                    return Integer.valueOf((int) value);
                }
                return Long.valueOf(value);
            } catch (NumberFormatException e) {
                throw error("Invalid number '" + token + "'");
            }
        }

        private void readDigits() {
            while (!isEnd() && isDigit(text.charAt(index))) {
                index++;
            }
        }

        private Object readLiteral(String literal, Object value) {
            if (text.regionMatches(index, literal, 0, literal.length())) {
                index += literal.length();
                return value;
            }
            throw error("Expected '" + literal + "'");
        }

        private void skipWhitespace() {
            while (!isEnd()) {
                char ch = text.charAt(index);
                if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t') {
                    index++;
                } else {
                    return;
                }
            }
        }

        private void expect(char expected) {
            if (isEnd() || text.charAt(index) != expected) {
                char actual = isEnd() ? '\0' : text.charAt(index);
                throw error("Expected '" + expected + "' but found '" + actual + "'");
            }
            index++;
        }

        private boolean consume(char ch) {
            if (!isEnd() && text.charAt(index) == ch) {
                index++;
                return true;
            }
            return false;
        }

        private boolean isEnd() {
            return index >= text.length();
        }

        private static boolean isDigit(char ch) {
            return ch >= '0' && ch <= '9';
        }

        private JsonException error(String message) {
            return new JsonException(message + " at index " + index);
        }
    }
}
