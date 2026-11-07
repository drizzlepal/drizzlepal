package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** SQL 语句格式化工具执行器（关键字大写 + 主子句换行缩进，轻量实现）。 */
@Component
public class SqlToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** SQL 关键字集合（用于识别与大写转换）。 */
    private static final Set<String> KEYWORDS = Set.of("SELECT", "FROM", "WHERE", "GROUP", "ORDER", "BY", "HAVING",
            "LIMIT", "OFFSET", "INSERT", "INTO", "UPDATE", "DELETE", "SET", "VALUES", "JOIN", "LEFT", "RIGHT", "INNER",
            "OUTER", "FULL", "CROSS", "UNION", "ALL", "ON", "AND", "OR", "NOT", "NULL", "AS", "DISTINCT", "CREATE",
            "ALTER", "DROP", "TABLE", "INDEX", "VIEW", "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "DEFAULT",
            "CONSTRAINT", "CHECK", "UNIQUE", "WITH", "CASE", "WHEN", "THEN", "ELSE", "END", "IS", "IN", "EXISTS",
            "BETWEEN", "LIKE", "ASC", "DESC", "COMMIT", "BEGIN", "DECLARE", "PROCEDURE", "FUNCTION", "TRIGGER",
            "DATABASE", "SCHEMA", "COLUMN", "ADD", "RENAME", "TO", "IF");

    /** 需前置换行的主子句（首个 token 除外）。 */
    private static final Set<String> BREAK_BEFORE = Set.of("SELECT", "FROM", "WHERE", "GROUP", "ORDER", "HAVING",
            "LIMIT", "OFFSET", "INSERT", "UPDATE", "DELETE", "VALUES", "JOIN", "LEFT", "RIGHT", "INNER", "OUTER",
            "FULL", "CROSS", "UNION", "WITH", "CREATE", "ALTER", "DROP", "BEGIN", "COMMIT", "SET");

    /** JOIN 前缀词：其后的 JOIN 不额外换行（已在前缀换行）。 */
    private static final Set<String> JOIN_PREFIX = Set.of("LEFT", "RIGHT", "INNER", "OUTER", "FULL", "CROSS");

    @Override
    public String code() {
        return "sql-format";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "SQL 语句");
        try {
            return Map.of("result", format(text));
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("SQL 格式化失败: " + ex.getMessage(), ex);
        }
    }

    private String format(String raw) {
        List<String> tokens = tokenize(raw);
        StringBuilder builder = new StringBuilder();
        boolean pendingJoinPrefix = false;
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            String upper = token.toUpperCase(Locale.ROOT);
            if (isWord(token) && KEYWORDS.contains(upper)) {
                boolean breakHere = builder.length() > 0 && BREAK_BEFORE.contains(upper) && !pendingJoinPrefix;
                if (breakHere && "SET".equals(upper) && !isAfterUpdate(tokens, i)) {
                    breakHere = false;
                }
                if (breakHere) {
                    builder.append('\n');
                }
                appendToken(builder, upper);
                pendingJoinPrefix = JOIN_PREFIX.contains(upper);
            } else {
                appendToken(builder, token);
                pendingJoinPrefix = false;
            }
        }
        return builder.toString().trim();
    }

    private boolean isAfterUpdate(List<String> tokens, int index) {
        for (int i = 0; i < index; i++) {
            if ("UPDATE".equalsIgnoreCase(tokens.get(i))) {
                return true;
            }
        }
        return false;
    }

    private boolean isWord(String token) {
        return !token.isEmpty() && token.chars().allMatch(ch -> Character.isLetterOrDigit(ch) || ch == '_');
    }

    private void appendToken(StringBuilder builder, String token) {
        if (builder.length() == 0) {
            builder.append(token);
            return;
        }
        char last = builder.charAt(builder.length() - 1);
        if (last == '\n' || last == ' ' || last == '(') {
            builder.append(token);
        } else if (token.equals(",") || token.equals(")")) {
            builder.append(token);
        } else {
            builder.append(' ').append(token);
        }
    }

    private List<String> tokenize(String sql) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (c == '\'') {
                flush(current, tokens);
                StringBuilder literal = new StringBuilder("'");
                i++;
                while (i < sql.length()) {
                    char lc = sql.charAt(i);
                    literal.append(lc);
                    if (lc == '\'') {
                        if (i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                            literal.append('\'');
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
                tokens.add(literal.toString());
                continue;
            }
            if (c == '"') {
                flush(current, tokens);
                StringBuilder quoted = new StringBuilder("\"");
                i++;
                while (i < sql.length() && sql.charAt(i) != '"') {
                    quoted.append(sql.charAt(i));
                    i++;
                }
                quoted.append('"');
                i++;
                tokens.add(quoted.toString());
                continue;
            }
            if (Character.isWhitespace(c)) {
                flush(current, tokens);
                i++;
                continue;
            }
            if (c == ',' || c == '(' || c == ')' || c == ';') {
                flush(current, tokens);
                tokens.add(String.valueOf(c));
                i++;
                continue;
            }
            current.append(c);
            i++;
        }
        flush(current, tokens);
        return tokens;
    }

    private void flush(StringBuilder current, List<String> tokens) {
        if (current.length() > 0) {
            tokens.add(current.toString());
            current.setLength(0);
        }
    }

}
