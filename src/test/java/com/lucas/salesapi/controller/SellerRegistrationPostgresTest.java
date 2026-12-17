package com.lucas.salesapi.controller;

import com.lucas.salesapi.integration.PostgresTestConfiguration;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Repete os testes de SellerRegistrationIntegrationTest em um PostgreSQL real; exige Docker. */
@Testcontainers(disabledWithoutDocker = true)
@Import(PostgresTestConfiguration.class)
class SellerRegistrationPostgresTest extends SellerRegistrationIntegrationTest {
}
