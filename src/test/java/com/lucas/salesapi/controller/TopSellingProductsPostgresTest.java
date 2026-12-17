package com.lucas.salesapi.controller;

import com.lucas.salesapi.integration.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Repete os testes de TopSellingProductsIntegrationTest em um PostgreSQL real; exige Docker. */
@Testcontainers(disabledWithoutDocker = true)
@Import(PostgresTestConfiguration.class)
class TopSellingProductsPostgresTest extends TopSellingProductsIntegrationTest {
}
