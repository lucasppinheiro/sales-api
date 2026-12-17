package com.lucas.salesapi.demo;

import com.lucas.salesapi.repository.ProductRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SellerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:demodb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles({"test", "demo"})
class DemoDataLoaderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DemoDataLoader demoDataLoader;

    @Test
    void shouldFillSummaryWithDemoSales() throws Exception {
        mockMvc.perform(get("/api/v1/vendors/summary")
                .param("startDate", "2026-10-01")
                .param("endDate", "2026-12-15"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(5)))
            .andExpect(jsonPath("$[?(@.sellerId == 3)].sellerName").value("Carla Souza Lima"));
    }

    @Test
    void shouldFillTopSellingProductsWithDemoSales() throws Exception {
        mockMvc.perform(get("/api/v1/products/top-selling")
                .param("startDate", "2026-10-01")
                .param("endDate", "2026-12-15"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(8)));
    }

    @Test
    void shouldAddProductsWithoutChangingSalesThatHaveNoItems() {
        jdbcTemplate.update("DELETE FROM sale_items");
        jdbcTemplate.update("DELETE FROM products");
        long salesBefore = saleRepository.count();
        long sellersBefore = sellerRepository.count();

        demoDataLoader.run(null);

        assertEquals(8, productRepository.count());
        assertEquals(sellersBefore, sellerRepository.count());
        assertTrue(saleRepository.count() > salesBefore);
        assertEquals(salesBefore, jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sales WHERE id NOT IN (SELECT sale_id FROM sale_items)", Long.class));
    }

    @Test
    void shouldNotDuplicateSalesWhenTableAlreadyHasData() {
        long salesBefore = saleRepository.count();

        assertTrue(salesBefore > 0);
        demoDataLoader.run(null);

        assertEquals(salesBefore, saleRepository.count());
    }
}
