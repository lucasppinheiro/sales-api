package com.lucas.salesapi.controller;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.integration.TestDatabase;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SellerRepository;
import com.lucas.salesapi.service.SaleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VendorControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SaleService saleService;

    private Seller lucas;
    private Seller marina;

    @BeforeEach
    void setUp() {
        TestDatabase.clear(jdbcTemplate);
        lucas = sellerRepository.save(new Seller("Lucas"));
        marina = sellerRepository.save(new Seller("Marina"));
    }

    @Test
    void shouldReturnVendorSummaryForGivenPeriod() throws Exception {
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 1), new BigDecimal("100.00"), lucas));
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 2), new BigDecimal("50.00"), lucas));
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 2), new BigDecimal("300.00"), marina));
        saleRepository.save(new Sale(LocalDate.of(2026, 2, 28), new BigDecimal("999.99"), lucas));

        mockMvc.perform(get("/api/v1/vendors/summary")
                .param("startDate", "2026-03-01")
                .param("endDate", "2026-03-03"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].sellerName").value("Marina"))
            .andExpect(jsonPath("$[0].totalSales").value(300.00))
            .andExpect(jsonPath("$[0].dailyAverageSales").value(100.00))
            .andExpect(jsonPath("$[1].sellerName").value("Lucas"))
            .andExpect(jsonPath("$[1].totalSales").value(150.00))
            .andExpect(jsonPath("$[1].dailyAverageSales").value(50.00));
    }

    @Test
    void shouldNotMixSellersWithSameName() throws Exception {
        Seller otherLucas = sellerRepository.save(new Seller("Lucas"));
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 1), new BigDecimal("100.00"), lucas));
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 2), new BigDecimal("50.00"), otherLucas));

        mockMvc.perform(get("/api/v1/vendors/summary")
                .param("startDate", "2026-03-01")
                .param("endDate", "2026-03-03"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].sellerId").value(lucas.getId()))
            .andExpect(jsonPath("$[0].totalSales").value(100.00))
            .andExpect(jsonPath("$[1].sellerId").value(otherLucas.getId()))
            .andExpect(jsonPath("$[1].totalSales").value(50.00));
    }

    @Test
    void shouldIgnoreCancelledSales() throws Exception {
        saleRepository.save(new Sale(LocalDate.of(2026, 3, 1), new BigDecimal("100.00"), lucas));
        Sale cancelled = saleRepository.save(
            new Sale(LocalDate.of(2026, 3, 2), new BigDecimal("50.00"), lucas));
        saleService.cancelSale(cancelled.getId(), new CancelSaleRequest("Registro duplicado"));

        mockMvc.perform(get("/api/v1/vendors/summary")
                .param("startDate", "2026-03-01")
                .param("endDate", "2026-03-02"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].sellerName").value("Lucas"))
            .andExpect(jsonPath("$[0].totalSales").value(100.00))
            .andExpect(jsonPath("$[0].dailyAverageSales").value(50.00));
    }

    @Test
    void shouldRejectInvalidPeriod() throws Exception {
        mockMvc.perform(get("/api/v1/vendors/summary")
                .param("startDate", "2026-03-10")
                .param("endDate", "2026-03-05"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("A data final deve ser maior ou igual a data inicial."));
    }
}
