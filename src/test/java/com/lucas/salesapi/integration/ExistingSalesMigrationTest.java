package com.lucas.salesapi.integration;

import com.lucas.salesapi.migration.V5__Restart_seller_ids;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Aplica as migrações sobre vendas criadas antes de existir o cadastro de vendedores. */
class ExistingSalesMigrationTest {

    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void migrateDatabaseWithExistingSales() {
        DataSource dataSource = dataSource();
        jdbcTemplate = new JdbcTemplate(dataSource);

        flyway(dataSource).target("3").load().clean();
        flyway(dataSource).target("3").load().migrate();
        insertExistingSales();
        flyway(dataSource).load().migrate();
    }

    protected DataSource dataSource() {
        return new DriverManagerDataSource(
            "jdbc:h2:mem:migrationdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @Test
    void shouldCreateSellersWithNameOfLastActiveSale() {
        List<Map<String, Object>> sellers = jdbcTemplate.queryForList("SELECT id, name FROM sellers ORDER BY id");

        assertEquals(List.of(1L, 7L), sellers.stream().map(seller -> seller.get("id")).toList());
        // A última venda do vendedor 1 está cancelada; a do vendedor 7 é a única que ele tem.
        assertEquals(List.of("Carla Souza Lima", "Bruno"), sellers.stream().map(seller -> seller.get("name")).toList());
    }

    @Test
    void shouldKeepExistingSales() {
        List<String> sales = jdbcTemplate.query(
            "SELECT sale_date, sale_value, seller_id, status FROM sales ORDER BY id",
            (row, index) -> row.getString(1) + " " + row.getBigDecimal(2) + " " + row.getLong(3) + " " + row.getString(4));

        assertEquals(List.of(
            "2026-03-01 10.00 1 ACTIVE",
            "2026-03-02 20.50 1 ACTIVE",
            "2026-03-03 30.00 1 CANCELLED",
            "2026-03-04 40.00 7 CANCELLED"
        ), sales);
        assertEquals("Nome no historico",
            jdbcTemplate.queryForObject("SELECT previous_seller_name FROM sale_history", String.class));
    }

    @Test
    void shouldNotReuseSellerIdsFromSalesOrHistory() {
        jdbcTemplate.update("INSERT INTO sellers (name) VALUES ('Novo')");

        assertEquals(10L, jdbcTemplate.queryForObject("SELECT id FROM sellers WHERE name = 'Novo'", Long.class));
    }

    @Test
    void shouldPreventDeletingSellerWithSales() {
        assertThrows(DataIntegrityViolationException.class,
            () -> jdbcTemplate.update("DELETE FROM sellers WHERE id = 1"));
    }

    private FluentConfiguration flyway(DataSource dataSource) {
        return Flyway.configure()
            .dataSource(dataSource)
            .cleanDisabled(false)
            .javaMigrations(new V5__Restart_seller_ids());
    }

    private void insertExistingSales() {
        jdbcTemplate.update("""
            INSERT INTO sales (sale_date, sale_value, seller_id, seller_name, status) VALUES
                ('2026-03-01', 10.00, 1, 'Carla Souza', 'ACTIVE'),
                ('2026-03-02', 20.50, 1, 'Carla Souza Lima', 'ACTIVE'),
                ('2026-03-03', 30.00, 1, 'Nome digitado errado', 'CANCELLED'),
                ('2026-03-04', 40.00, 7, 'Bruno', 'CANCELLED')
            """);
        jdbcTemplate.update("""
            INSERT INTO sale_history (sale_id, action, changed_at, previous_sale_date, previous_sale_value,
                                      previous_seller_id, previous_seller_name)
            SELECT id, 'CORRECTION', CURRENT_TIMESTAMP, sale_date, sale_value, 9, 'Nome no historico'
            FROM sales WHERE sale_date = '2026-03-01'
            """);
    }
}
