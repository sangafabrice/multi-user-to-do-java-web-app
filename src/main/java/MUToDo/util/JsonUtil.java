package MUToDo.util;

import MUToDo.model.Todo;
import MUToDo.model.User;
import MUToDo.service.AppException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Self-contained RFC-8259 JSON parser and serializer, plus safe DTO mapping
 * that never exposes sensitive fields such as password hashes.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    public static Map<String, Object> toUserDto(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("email", user.getEmail());
        map.put("createdAt", user.getCreatedAt().toString());
        return map;
    }

    public static Map<String, Object> toTodoDto(Todo todo) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", todo.getId());
        map.put("userId", todo.getUserId());
        map.put("title", todo.getTitle());
        map.put("description", todo.getDescription());
        map.put("completed", todo.isCompleted());
        map.put("createdAt", todo.getCreatedAt().toString());
        map.put("updatedAt", todo.getUpdatedAt().toString());
        map.put("dueDate", todo.getDueDate() != null ? todo.getDueDate().toString() : null);
        return map;
    }

    public static List<Map<String, Object>> toTodoDtoList(List<Todo> todos) {
        List<Map<String, Object>> list = new ArrayList<>(todos.size());
        for (Todo todo : todos) {
            list.add(toTodoDto(todo));
        }
        return list;
    }

    public static Map<String, Object> parseObject(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw AppException.badRequest("Request body must be a valid JSON object.");
        }
        Parser parser = new Parser(json);
        Object parsed = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) {
            throw AppException.badRequest("Unexpected trailing characters in JSON body.");
        }
        if (!(parsed instanceof Map)) {
            throw AppException.badRequest("JSON body must be an object.");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) parsed;
        return result;
    }

    public static String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof String) {
            return (String) val;
        }
        throw AppException.badRequest("Field '" + key + "' must be a string.");
    }

    public static Boolean getBoolean(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Boolean) {
            return (Boolean) val;
        }
        throw AppException.badRequest("Field '" + key + "' must be a boolean.");
    }

    public static String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        writeValue(value, sb);
        return sb.toString();
    }

    private static void writeValue(Object value, StringBuilder sb) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof Boolean || value instanceof Number) {
            sb.append(value.toString());
        } else if (value instanceof String) {
            writeString((String) value, sb);
        } else if (value instanceof Map<?, ?>) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeString(String.valueOf(entry.getKey()), sb);
                sb.append(':');
                writeValue(entry.getValue(), sb);
            }
            sb.append('}');
        } else if (value instanceof Iterable<?>) {
            sb.append('[');
            boolean first = true;
            for (Object item : (Iterable<?>) value) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeValue(item, sb);
            }
            sb.append(']');
        } else {
            writeString(String.valueOf(value), sb);
        }
    }

    private static void writeString(String s, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        sb.append('"');
    }

    private static final class Parser {
        private final String input;
        private int pos;

        Parser(String input) {
            this.input = input;
        }

        void skipWhitespace() {
            while (pos < input.length()) {
                char c = input.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        boolean isAtEnd() {
            return pos >= input.length();
        }

        Object parseValue() {
            skipWhitespace();
            if (isAtEnd()) {
                throw AppException.badRequest("Unexpected end of JSON input.");
            }
            char c = input.charAt(pos);
            switch (c) {
                case '{':
                    return parseObjectInternal();
                case '[':
                    return parseArrayInternal();
                case '"':
                    return parseString();
                case 't':
                    return parseLiteral("true", Boolean.TRUE);
                case 'f':
                    return parseLiteral("false", Boolean.FALSE);
                case 'n':
                    return parseLiteral("null", null);
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        return parseNumber();
                    }
                    throw AppException.badRequest("Invalid JSON token at position " + pos + ".");
            }
        }

        private Map<String, Object> parseObjectInternal() {
            pos++; // '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (!isAtEnd() && input.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (isAtEnd() || input.charAt(pos) != '"') {
                    throw AppException.badRequest("Expected JSON object key at position " + pos + ".");
                }
                String key = parseString();
                skipWhitespace();
                if (isAtEnd() || input.charAt(pos) != ':') {
                    throw AppException.badRequest("Expected ':' after object key at position " + pos + ".");
                }
                pos++;
                Object val = parseValue();
                map.put(key, val);
                skipWhitespace();
                if (isAtEnd()) {
                    throw AppException.badRequest("Unterminated JSON object.");
                }
                char next = input.charAt(pos++);
                if (next == '}') {
                    return map;
                }
                if (next != ',') {
                    throw AppException.badRequest("Expected ',' or '}' in JSON object at position " + (pos - 1) + ".");
                }
            }
        }

        private List<Object> parseArrayInternal() {
            pos++; // '['
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (!isAtEnd() && input.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (isAtEnd()) {
                    throw AppException.badRequest("Unterminated JSON array.");
                }
                char next = input.charAt(pos++);
                if (next == ']') {
                    return list;
                }
                if (next != ',') {
                    throw AppException.badRequest("Expected ',' or ']' in JSON array at position " + (pos - 1) + ".");
                }
            }
        }

        private String parseString() {
            pos++; // '"'
            StringBuilder sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= input.length()) {
                        throw AppException.badRequest("Unterminated escape sequence in JSON string.");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"':
                        case '\\':
                        case '/':
                            sb.append(esc);
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'n':
                            sb.append('\n');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'u':
                            if (pos + 4 > input.length()) {
                                throw AppException.badRequest("Invalid Unicode escape in JSON string.");
                            }
                            String hex = input.substring(pos, pos + 4);
                            pos += 4;
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw AppException.badRequest("Invalid Unicode escape: \\u" + hex);
                            }
                            break;
                        default:
                            throw AppException.badRequest("Invalid JSON escape: \\" + esc);
                    }
                } else if (c < 0x20) {
                    throw AppException.badRequest("Unescaped control character in JSON string.");
                } else {
                    sb.append(c);
                }
            }
            throw AppException.badRequest("Unterminated JSON string.");
        }

        private Object parseLiteral(String literal, Object value) {
            if (!input.startsWith(literal, pos)) {
                throw AppException.badRequest("Invalid JSON literal at position " + pos + ".");
            }
            pos += literal.length();
            return value;
        }

        private Number parseNumber() {
            int start = pos;
            if (input.charAt(pos) == '-') {
                pos++;
            }
            if (pos >= input.length() || !Character.isDigit(input.charAt(pos))) {
                throw AppException.badRequest("Invalid JSON number at position " + start + ".");
            }
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            boolean isDecimal = false;
            if (pos < input.length() && input.charAt(pos) == '.') {
                isDecimal = true;
                pos++;
                if (pos >= input.length() || !Character.isDigit(input.charAt(pos))) {
                    throw AppException.badRequest("Invalid decimal number at position " + start + ".");
                }
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < input.length() && (input.charAt(pos) == 'e' || input.charAt(pos) == 'E')) {
                isDecimal = true;
                pos++;
                if (pos < input.length() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
                    pos++;
                }
                if (pos >= input.length() || !Character.isDigit(input.charAt(pos))) {
                    throw AppException.badRequest("Invalid exponent in JSON number at position " + start + ".");
                }
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            String numStr = input.substring(start, pos);
            try {
                return isDecimal ? Double.valueOf(numStr) : Long.valueOf(numStr);
            } catch (NumberFormatException e) {
                throw AppException.badRequest("Invalid JSON number: " + numStr);
            }
        }
    }
}
