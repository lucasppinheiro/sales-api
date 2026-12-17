package com.lucas.salesapi.demo;

import com.lucas.salesapi.domain.Product;
import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.repository.ProductRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SellerRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carrega dados fictícios. Ativo somente no perfil "demo".
 * Há vendas sem itens, como as registradas antes do cadastro de produtos, e vendas com itens.
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataLoader.class);

    private final SaleRepository saleRepository;
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final DataSource dataSource;

    public DemoDataLoader(SaleRepository saleRepository, SellerRepository sellerRepository,
                          ProductRepository productRepository, DataSource dataSource) {
        this.saleRepository = saleRepository;
        this.sellerRepository = sellerRepository;
        this.productRepository = productRepository;
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (sellerRepository.count() == 0) {
            loadSalesWithoutItems();
        }
        if (productRepository.count() == 0) {
            createSalesWithItems();
            LOGGER.info("Dados de demonstracao carregados: {} vendas", saleRepository.count());
        }
    }

    private void loadSalesWithoutItems() {
        ResourceDatabasePopulator populator =
            new ResourceDatabasePopulator(new ClassPathResource("db/demo/sales.sql"));
        populator.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        populator.execute(dataSource);
    }

    private void createSalesWithItems() {
        Product keyboard = product("Teclado mecânico", "349.90");
        Product mouse = product("Mouse sem fio", "129.90");
        Product monitor = product("Monitor 24 polegadas", "899.00");
        Product headset = product("Headset USB", "219.90");
        Product webcam = product("Webcam Full HD", "279.00");
        Product cable = product("Cabo HDMI 2 m", "39.90");
        Product stand = product("Suporte para notebook", "159.90");
        Product chair = product("Cadeira ergonômica", "1290.00");

        Seller ana = seller("Ana Ribeiro");
        Seller bruno = seller("Bruno Martins");
        Seller carla = seller("Carla Souza Lima");
        Seller diego = seller("Diego Ferreira");
        Seller elisa = seller("Elisa Nogueira");

        sale("2026-10-06", ana, Map.of(keyboard, 2, mouse, 2));
        sale("2026-10-14", bruno, Map.of(monitor, 1, cable, 2));
        sale("2026-10-21", carla, Map.of(chair, 2));
        sale("2026-10-29", diego, Map.of(headset, 3));
        sale("2026-11-04", elisa, Map.of(webcam, 1, headset, 1));
        sale("2026-11-12", ana, Map.of(monitor, 2, cable, 4, stand, 2));
        sale("2026-11-19", bruno, Map.of(keyboard, 1, mouse, 3));
        sale("2026-11-27", carla, Map.of(keyboard, 4, mouse, 6, cable, 5));
        sale("2026-12-02", diego, Map.of(stand, 2, webcam, 2));
        sale("2026-12-08", elisa, Map.of(monitor, 1, chair, 1));
        sale("2026-12-10", ana, Map.of(keyboard, 2, headset, 1));
        sale("2026-12-15", bruno, Map.of(mouse, 4, cable, 3));
    }

    private Product product(String name, String price) {
        return productRepository.save(new Product(name, new BigDecimal(price)));
    }

    private Seller seller(String name) {
        return sellerRepository.findFirstByNameOrderById(name)
            .orElseGet(() -> sellerRepository.save(new Seller(name)));
    }

    private void sale(String saleDate, Seller seller, Map<Product, Integer> quantities) {
        saleRepository.save(new Sale(LocalDate.parse(saleDate), seller, quantities));
    }
}
