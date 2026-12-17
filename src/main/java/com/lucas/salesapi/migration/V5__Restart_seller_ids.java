package com.lucas.salesapi.migration;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.stereotype.Component;

/**
 * Faz os próximos vendedores receberem ids ainda não usados em vendas nem no histórico.
 * É uma migração em Java porque o SQL só aceita um número fixo em RESTART WITH.
 */
@Component
public class V5__Restart_seller_ids extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws SQLException {
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("ALTER TABLE sellers ALTER COLUMN id RESTART WITH " + (findLastUsedId(statement) + 1));
        }
    }

    private long findLastUsedId(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("""
            SELECT COALESCE(MAX(used.id), 0)
            FROM (SELECT id FROM sellers UNION ALL SELECT previous_seller_id FROM sale_history) used
            """)) {
            result.next();
            return result.getLong(1);
        }
    }
}
