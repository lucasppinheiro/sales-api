package com.lucas.salesapi.demo;

import com.lucas.salesapi.repository.SaleRepository;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/** Preenche uma base vazia com vendas fictícias. Ativo somente no perfil "demo". */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataLoader.class);

    private final SaleRepository saleRepository;
    private final DataSource dataSource;

    public DemoDataLoader(SaleRepository saleRepository, DataSource dataSource) {
        this.saleRepository = saleRepository;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (saleRepository.count() > 0) {
            return;
        }

        ResourceDatabasePopulator populator =
            new ResourceDatabasePopulator(new ClassPathResource("db/demo/sales.sql"));
        populator.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        populator.execute(dataSource);
        LOGGER.info("Vendas de demonstracao carregadas: {}", saleRepository.count());
    }
}
