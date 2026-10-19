package com.drizzlepal.domains.auth.domain.service;

import java.util.ArrayList;
import java.util.List;

/**
 * 引号与注释感知的 SQL 语句切割器（纯静态工具，导入备份脚本时按分号拆分语句）。
 *
 * <p>
 * 切割时正确跳过：单引号字符串（含 {@code ''} 转义）、带 E 前缀的转义字符串（含反斜杠转义）、
 * 双引号标识符（含 {@code ""} 转义）、双横线行注释与斜杠星号块注释； 仅含注释或空白的片段不会产出语句，语句尾部的分号会被剥离。
 * </p>
 */
public final class SqlStatementSplitter {

    private SqlStatementSplitter() { }

    /**
     * 按分号把 SQL 脚本拆分为语句列表（保持原有顺序）。
     *
     * @param script
     *        SQL 脚本全文
     * @return 拆分后的语句列表（不含结尾分号）；脚本为空返回空列表
     */
    public static List<String> split(String script) {
        List<String> statements = new ArrayList<>();
        if (script == null || script.isEmpty()) {
            return statements;
        }
        StringBuilder current = new StringBuilder();
        boolean hasContent = false;
        int i = 0;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (c == '-' && i + 1 < script.length() && script.charAt(i + 1) == '-') {
                i = appendLineComment(script, i, current);
                continue;
            }
            if (c == '/' && i + 1 < script.length() && script.charAt(i + 1) == '*') {
                i = appendBlockComment(script, i, current);
                continue;
            }
            if (c == '\'') {
                int end = scanString(script, i, isEscapeString(script, i));
                current.append(script, i, end);
                hasContent = true;
                i = end;
                continue;
            }
            if (c == '"') {
                int end = scanQuotedIdentifier(script, i);
                current.append(script, i, end);
                hasContent = true;
                i = end;
                continue;
            }
            if (c == ';') {
                if (hasContent) {
                    String statement = current.toString().trim();
                    if (!statement.isEmpty()) {
                        statements.add(statement);
                    }
                }
                current.setLength(0);
                hasContent = false;
                i++;
                continue;
            }
            if (!Character.isWhitespace(c)) {
                hasContent = true;
            }
            current.append(c);
            i++;
        }
        if (hasContent) {
            String statement = current.toString().trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }

    private static int appendLineComment(String script, int start, StringBuilder current) {
        int lineEnd = script.indexOf('\n', start);
        int end = lineEnd < 0 ? script.length() : lineEnd;
        current.append(script, start, end);
        return end;
    }

    private static int appendBlockComment(String script, int start, StringBuilder current) {
        int marker = script.indexOf("*/", start + 2);
        int end = marker < 0 ? script.length() : marker + 2;
        current.append(script, start, end);
        return end;
    }

    private static boolean isEscapeString(String script, int quoteIndex) {
        int before = quoteIndex - 1;
        if (before < 0 || (script.charAt(before) != 'E' && script.charAt(before) != 'e')) {
            return false;
        }
        int twoBefore = before - 1;
        return twoBefore < 0 || !isIdentifierChar(script.charAt(twoBefore));
    }

    private static boolean isIdentifierChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$';
    }

    private static int scanString(String script, int start, boolean escapeString) {
        int i = start + 1;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (escapeString && c == '\\') {
                i += 2;
                continue;
            }
            if (c == '\'') {
                if (i + 1 < script.length() && script.charAt(i + 1) == '\'') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return script.length();
    }

    private static int scanQuotedIdentifier(String script, int start) {
        int i = start + 1;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (c == '"') {
                if (i + 1 < script.length() && script.charAt(i + 1) == '"') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return script.length();
    }

}
