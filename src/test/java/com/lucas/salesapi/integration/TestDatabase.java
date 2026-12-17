package com.lucas.salesapi.integration;

import org.springframework.jdbc.core.JdbcTemplate;

/** Limpa as tabelas na ordem exigida pelas chaves estrangeiras. */
public final class TestDatabase {

    private TestDatabase() {
    }

    public static void clear(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.update("DELETE FROM sale_history_items");
        jdbcTemplate.update("DELETE FROM sale_history");
        jdbcTemplate.update("DELETE FROM sale_items");
        jdbcTemplate.update("DELETE FROM sales");
        jdbcTemplate.update("DELETE FROM sellers");
        jdbcTemplate.update("DELETE FROM products");
    }
}
