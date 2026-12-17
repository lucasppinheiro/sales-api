package com.lucas.salesapi.controller;

import com.lucas.salesapi.domain.Product;
import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.integration.TestDatabase;
import com.lucas.salesapi.repository.ProductRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SellerRepository;
import com.lucas.salesapi.service.SaleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TopSellingProductsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SaleService saleService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Seller seller;
    private Product keyboard;
    private Product mouse;
    private Product cable;

    @BeforeEach
    void setUp() {
        TestDatabase.clear(jdbcTemplate);
        seller = sellerRepository.save(new Seller("Ana"));
        keyboard = productRepository.save(new Product("Teclado", new BigDecimal("250.00")));
        mouse = productRepository.save(new Product("Mouse", new BigDecimal("100.00")));
        cable = productRepository.save(new Product("Cabo", new BigDecimal("20.00")));
    }

    @Test
    void shouldRankProductsByQuantityAndThenByTotal() throws Exception {
        saveSale("2026-03-01", Map.of(keyboard, 2, mouse, 1));
        saveSale("2026-03-02", Map.of(mouse, 1, cable, 5));

        topSelling("2026-03-01", "2026-03-31")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].productName", contains("Cabo", "Teclado", "Mouse")))
            .andExpect(jsonPath("$[*].quantitySold", contains(5, 2, 2)))
            .andExpect(jsonPath("$[*].totalSales", contains(100.00, 500.00, 200.00)))
            .andExpect(jsonPath("$[0].productId").value(cable.getId()));
    }

    @Test
    void shouldAddSalesMadeWithDifferentPrices() throws Exception {
        saveSale("2026-03-01", Map.of(keyboard, 1));
        keyboard.update("Teclado", new BigDecimal("300.00"));
        productRepository.save(keyboard);
        saveSale("2026-03-02", Map.of(keyboard, 2));

        topSelling("2026-03-01", "2026-03-31")
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].quantitySold").value(3))
            .andExpect(jsonPath("$[0].totalSales").value(850.00));
    }

    @Test
    void shouldIncludeBothLimitsAndIgnoreSalesOutsidePeriod() throws Exception {
        saveSale("2026-02-28", Map.of(keyboard, 9));
        saveSale("2026-03-01", Map.of(mouse, 1));
        saveSale("2026-03-31", Map.of(mouse, 1));
        saveSale("2026-04-01", Map.of(keyboard, 9));

        topSelling("2026-03-01", "2026-03-31")
            .andExpect(jsonPath("$[*].productName", contains("Mouse")))
            .andExpect(jsonPath("$[0].quantitySold").value(2));
    }

    @Test
    void shouldIgnoreCancelledSales() throws Exception {
        saveSale("2026-03-01", Map.of(mouse, 1));
        Sale cancelled = saveSale("2026-03-01", Map.of(keyboard, 9));
        saleService.cancelSale(cancelled.getId(), new CancelSaleRequest("Cliente desistiu"));

        topSelling("2026-03-01", "2026-03-31")
            .andExpect(jsonPath("$[*].productName", contains("Mouse")));
    }

    @Test
    void shouldLimitNumberOfProducts() throws Exception {
        saveSale("2026-03-01", Map.of(keyboard, 1, mouse, 2, cable, 3));

        mockMvc.perform(get("/api/v1/products/top-selling")
                .param("startDate", "2026-03-01").param("endDate", "2026-03-31").param("limit", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].productName", contains("Cabo", "Mouse")));
        mockMvc.perform(get("/api/v1/products/top-selling")
                .param("startDate", "2026-03-01").param("endDate", "2026-03-31").param("limit", "51"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", contains("limit: O limite deve estar entre 1 e 50.")));
    }

    @Test
    void shouldRejectInvalidPeriod() throws Exception {
        topSelling("2026-03-10", "2026-03-05")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("A data final deve ser maior ou igual a data inicial."));
    }

    private ResultActions topSelling(String startDate, String endDate) throws Exception {
        return mockMvc.perform(get("/api/v1/products/top-selling")
            .param("startDate", startDate)
            .param("endDate", endDate));
    }

    private Sale saveSale(String saleDate, Map<Product, Integer> quantities) {
        return saleRepository.save(new Sale(LocalDate.parse(saleDate), seller, quantities));
    }
}
