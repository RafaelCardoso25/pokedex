package br.pucminas.pokedex.seed;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lê os comandos {@code INSERT INTO tabela (colunas) VALUES (...), (...);} de um script SQL
 * e devolve as linhas de cada tabela como mapas "coluna -> valor".
 *
 * <p>Suporta números inteiros, strings entre aspas simples (com {@code ''} como aspas escapadas)
 * e {@code NULL}. Os demais comandos (CREATE TABLE, SELECT...) são ignorados, pois a estrutura
 * das tabelas não é necessária para montar os documentos do MongoDB.</p>
 */
public final class SqlScriptParser {

    private final String sql;
    private int pos;

    private SqlScriptParser(String sql) {
        this.sql = sql;
    }

    /** @return mapa "nome da tabela -> linhas", na ordem em que aparecem no script. */
    public static Map<String, List<Map<String, Object>>> parse(String sql) {
        return new SqlScriptParser(sql).parseAll();
    }

    private Map<String, List<Map<String, Object>>> parseAll() {
        Map<String, List<Map<String, Object>>> tables = new LinkedHashMap<>();
        String upper = sql.toUpperCase(Locale.ROOT);

        while (true) {
            int insert = upper.indexOf("INSERT INTO", pos);
            if (insert < 0) {
                return tables;
            }
            pos = insert + "INSERT INTO".length();

            String table = readIdentifier();
            List<String> columns = readColumnList();
            expectKeyword("VALUES");

            List<Map<String, Object>> rows = tables.computeIfAbsent(table, t -> new ArrayList<>());
            while (true) {
                List<Object> values = readValueTuple();
                if (values.size() != columns.size()) {
                    throw error("Tabela " + table + ": esperava " + columns.size()
                            + " valores, encontrou " + values.size());
                }
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    row.put(columns.get(i), values.get(i));
                }
                rows.add(row);

                skipWhitespace();
                char next = peek();
                if (next == ',') {
                    pos++;
                } else if (next == ';') {
                    pos++;
                    break;
                } else {
                    throw error("Esperava ',' ou ';' depois de uma linha de " + table);
                }
            }
        }
    }

    private List<String> readColumnList() {
        expect('(');
        List<String> columns = new ArrayList<>();
        while (true) {
            columns.add(readIdentifier());
            skipWhitespace();
            char c = next();
            if (c == ')') {
                return columns;
            }
            if (c != ',') {
                throw error("Esperava ',' ou ')' na lista de colunas");
            }
        }
    }

    private List<Object> readValueTuple() {
        expect('(');
        List<Object> values = new ArrayList<>();
        while (true) {
            values.add(readValue());
            skipWhitespace();
            char c = next();
            if (c == ')') {
                return values;
            }
            if (c != ',') {
                throw error("Esperava ',' ou ')' na lista de valores");
            }
        }
    }

    private Object readValue() {
        skipWhitespace();
        char c = peek();
        if (c == '\'') {
            return readString();
        }
        int start = pos;
        while (pos < sql.length() && sql.charAt(pos) != ',' && sql.charAt(pos) != ')') {
            pos++;
        }
        String raw = sql.substring(start, pos).trim();
        if (raw.equalsIgnoreCase("NULL")) {
            return null;
        }
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException e) {
            throw error("Valor não suportado: " + raw);
        }
    }

    private String readString() {
        pos++; // aspas de abertura
        StringBuilder sb = new StringBuilder();
        while (pos < sql.length()) {
            char c = sql.charAt(pos++);
            if (c == '\'') {
                if (pos < sql.length() && sql.charAt(pos) == '\'') {
                    sb.append('\''); // '' dentro da string = uma aspa simples (ex.: Farfetch''d)
                    pos++;
                } else {
                    return sb.toString();
                }
            } else {
                sb.append(c);
            }
        }
        throw error("String não fechada");
    }

    private String readIdentifier() {
        skipWhitespace();
        boolean quoted = peek() == '`';
        if (quoted) {
            pos++;
        }
        int start = pos;
        while (pos < sql.length()) {
            char c = sql.charAt(pos);
            if (quoted ? c == '`' : !(Character.isLetterOrDigit(c) || c == '_')) {
                break;
            }
            pos++;
        }
        String name = sql.substring(start, pos);
        if (quoted) {
            expect('`');
        }
        if (name.isEmpty()) {
            throw error("Identificador esperado");
        }
        return name;
    }

    private void expectKeyword(String keyword) {
        skipWhitespace();
        if (!sql.regionMatches(true, pos, keyword, 0, keyword.length())) {
            throw error("Esperava " + keyword);
        }
        pos += keyword.length();
    }

    private void expect(char expected) {
        skipWhitespace();
        if (next() != expected) {
            throw error("Esperava '" + expected + "'");
        }
    }

    private void skipWhitespace() {
        while (pos < sql.length() && Character.isWhitespace(sql.charAt(pos))) {
            pos++;
        }
    }

    private char peek() {
        if (pos >= sql.length()) {
            throw error("Fim inesperado do script");
        }
        return sql.charAt(pos);
    }

    private char next() {
        char c = peek();
        pos++;
        return c;
    }

    private IllegalArgumentException error(String message) {
        long line = sql.substring(0, Math.min(pos, sql.length())).chars().filter(ch -> ch == '\n').count() + 1;
        return new IllegalArgumentException(message + " (linha " + line + " do script SQL)");
    }
}
