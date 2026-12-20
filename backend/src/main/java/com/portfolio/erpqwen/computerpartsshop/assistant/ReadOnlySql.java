package com.portfolio.erpqwen.computerpartsshop.assistant;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Array;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Runs SQL written by the model, on the read-only database login. That login can only
 * SELECT from the business tables (it cannot see the auth schema), every transaction is
 * read-only and statements time out after 5 s. The checks here are an extra layer: one
 * SELECT statement only, at most {@link #MAX_ROWS} rows.
 *
 * <p>The pool is kept private (not a DataSource bean) so it never replaces the app's own.
 * It connects on first use, so the backend starts even if nobody asks a SQL question.
 */
@Component
class ReadOnlySql implements DisposableBean {

    static final int MAX_ROWS = 50;

    private static final Pattern STARTS_WITH_SELECT = Pattern.compile("^(select|with)\\b.*",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private final HikariDataSource dataSource;
    private final JdbcClient jdbc;

    ReadOnlySql(@Value("${erp.ai-datasource.url}") String url,
            @Value("${erp.ai-datasource.username}") String username,
            @Value("${erp.ai-datasource.password}") String password) {
        dataSource = new HikariDataSource();
        dataSource.setPoolName("ai-readonly");
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setReadOnly(true);
        dataSource.setMaximumPoolSize(2);
        dataSource.setMinimumIdle(0);
        jdbc = JdbcClient.create(dataSource);
    }

    /** Checks the statement and returns its rows as column -> value maps. */
    List<Map<String, Object>> query(String sql) {
        String statement = normalize(sql);
        String limited = "SELECT * FROM (\n" + statement + "\n) AS ai_query LIMIT " + MAX_ROWS;
        return jdbc.sql(limited).query((rs, n) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            int columns = rs.getMetaData().getColumnCount();
            for (int i = 1; i <= columns; i++) {
                row.put(rs.getMetaData().getColumnLabel(i), plain(rs.getObject(i)));
            }
            return row;
        }).list();
    }

    /** Trims trailing semicolons; rejects anything that is not a single SELECT. */
    static String normalize(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("The SQL is empty.");
        }
        String statement = sql.strip().replaceAll("^```(?:sql)?|```$", "").strip();
        statement = statement.replaceAll("[;\\s]+$", "");
        if (statement.contains(";")) {
            throw new IllegalArgumentException("Only one statement is allowed.");
        }
        if (!STARTS_WITH_SELECT.matcher(statement).matches()) {
            throw new IllegalArgumentException("Only SELECT queries are allowed.");
        }
        // A data-changing CTE (WITH x AS (DELETE ...) SELECT ...) passes this check, but the
        // login's read-only transactions and missing write grants reject it in the database.
        return looseIlike(statement);
    }

    /**
     * Small models write name = 'Gryphon' or name ILIKE 'Gryphon' when they mean "contains
     * Gryphon", and then report that nothing exists. Both only match the exact full name, so a
     * name column compared with a plain text becomes ILIKE '%Gryphon%'.
     */
    static String looseIlike(String statement) {
        String names = statement.replaceAll("(?i)\\b((?:\\w+\\.)?\\w*name)\\s*=\\s*'([^'%_]+)'", "$1 ILIKE '%$2%'");
        return names.replaceAll("(?i)(\\bILIKE\\s+)'([^'%_]+)'", "$1'%$2%'");
    }

    /** Numbers, text and booleans as they are; dates, JSON, arrays and the rest as strings. */
    private static Object plain(Object value) throws SQLException {
        if (value == null || value instanceof Number || value instanceof String || value instanceof Boolean) {
            return value;
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant().toString();
        }
        if (value instanceof Array array) {
            return Arrays.toString((Object[]) array.getArray());
        }
        return value.toString(); // jsonb (PGobject), intervals, ...
    }

    @Override
    public void destroy() {
        dataSource.close();
    }
}
