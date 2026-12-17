package com.lucas.salesapi.controller;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.repository.SaleHistoryRepository;
import com.lucas.salesapi.repository.SaleRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SaleControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private SaleHistoryRepository saleHistoryRepository;

    @BeforeEach
    void setUp() {
        saleHistoryRepository.deleteAll();
        saleRepository.deleteAll();
    }

    @Test
    void shouldCreateSaleSuccessfully() throws Exception {
        String payload = "{"
            + "\"saleDate\":\"2024-03-10\","
            + "\"value\":1200.50,"
            + "\"sellerId\":10,"
            + "\"sellerName\":\"Lucas Silva\""
            + "}";

        mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", matchesPattern("/api/v1/sales/\\d+")))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.saleDate").value("2024-03-10"))
            .andExpect(jsonPath("$.value").value(1200.50))
            .andExpect(jsonPath("$.sellerId").value(10))
            .andExpect(jsonPath("$.sellerName").value("Lucas Silva"));
    }

    @Test
    void shouldRejectInvalidPayload() throws Exception {
        String payload = "{"
            + "\"saleDate\":\"2099-03-20\","
            + "\"value\":0,"
            + "\"sellerName\":\"\""
            + "}";

        mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", hasSize(4)));
    }

    @Test
    void shouldReturnCreatedSaleFromLocationHeader() throws Exception {
        String payload = "{"
            + "\"saleDate\":\"2024-03-10\","
            + "\"value\":1200.50,"
            + "\"sellerId\":10,"
            + "\"sellerName\":\"Lucas Silva\""
            + "}";

        String location = mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saleDate").value("2024-03-10"))
            .andExpect(jsonPath("$.value").value(1200.50))
            .andExpect(jsonPath("$.sellerId").value(10))
            .andExpect(jsonPath("$.sellerName").value("Lucas Silva"));
    }

    @Test
    void shouldReturnNotFoundWhenSaleDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/sales/{id}", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    @Test
    void shouldRejectSellerNameLongerThanColumn() throws Exception {
        String payload = "{"
            + "\"saleDate\":\"2024-03-10\","
            + "\"value\":10.00,"
            + "\"sellerId\":10,"
            + "\"sellerName\":\"" + "a".repeat(121) + "\""
            + "}";

        mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", hasSize(1)));
    }

    @Test
    void shouldListSalesFromNewestToOldestInPages() throws Exception {
        saveSale("2026-03-01", "10.00", 1L);
        saveSale("2026-03-03", "30.00", 1L);
        saveSale("2026-03-02", "20.00", 2L);

        mockMvc.perform(get("/api/v1/sales").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(30.00, 20.00)))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(2))
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/v1/sales").param("size", "2").param("page", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(10.00)));
    }

    @Test
    void shouldListMostRecentlyRegisteredFirstWhenDatesAreEqual() throws Exception {
        saveSale("2026-03-01", "10.00", 1L);
        saveSale("2026-03-01", "20.00", 1L);

        mockMvc.perform(get("/api/v1/sales"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(20.00, 10.00)));
    }

    @Test
    void shouldFilterSalesByPeriodIncludingBothLimits() throws Exception {
        saveSale("2026-02-28", "10.00", 1L);
        saveSale("2026-03-01", "20.00", 1L);
        saveSale("2026-03-31", "30.00", 1L);
        saveSale("2026-04-01", "40.00", 1L);

        mockMvc.perform(get("/api/v1/sales").param("startDate", "2026-03-01").param("endDate", "2026-03-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(30.00, 20.00)));
    }

    @Test
    void shouldFilterSalesBySeller() throws Exception {
        saveSale("2026-03-01", "10.00", 1L);
        saveSale("2026-03-01", "20.00", 2L);

        mockMvc.perform(get("/api/v1/sales").param("sellerId", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(20.00)));
    }

    @Test
    void shouldRejectListWithInvalidPeriod() throws Exception {
        mockMvc.perform(get("/api/v1/sales").param("startDate", "2026-03-10").param("endDate", "2026-03-05"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("A data final deve ser maior ou igual a data inicial."));
    }

    @Test
    void shouldRejectPaginationOutsideLimits() throws Exception {
        mockMvc.perform(get("/api/v1/sales").param("page", "-1").param("size", "101"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Erro de validacao."))
            .andExpect(jsonPath("$.details", contains(
                "page: A pagina deve ser maior ou igual a zero.",
                "size: O tamanho da pagina deve estar entre 1 e 100."
            )));
    }

    @Test
    void shouldCorrectSale() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", 1L).getId();

        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-02", "15.50", 2L, " Marina ")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.saleDate").value("2026-03-02"))
            .andExpect(jsonPath("$.value").value(15.50))
            .andExpect(jsonPath("$.sellerId").value(2))
            .andExpect(jsonPath("$.sellerName").value("Marina"));

        mockMvc.perform(get("/api/v1/sales/{id}", id))
            .andExpect(jsonPath("$.value").value(15.50));
    }

    @Test
    void shouldKeepPreviousDataInHistoryWhenSaleIsCorrected() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", 1L).getId();
        correctSale(id, salePayload("2026-03-02", "15.50", 2L, "Marina"));
        correctSale(id, salePayload("2026-03-02", "18.00", 2L, "Marina"));

        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].action", contains("CORRECTION", "CORRECTION")))
            .andExpect(jsonPath("$[0].changedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].previous.saleDate").value("2026-03-01"))
            .andExpect(jsonPath("$[0].previous.value").value(10.00))
            .andExpect(jsonPath("$[0].previous.sellerId").value(1))
            .andExpect(jsonPath("$[0].previous.sellerName").value("Vendedor 1"))
            .andExpect(jsonPath("$[1].previous.value").value(15.50));
    }

    @Test
    void shouldNotRecordHistoryWhenCorrectionChangesNothing() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", 1L).getId();
        correctSale(id, salePayload("2026-03-01", "10.0", 1L, "Vendedor 1"));

        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldRejectCorrectionWithInvalidData() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", 1L).getId();

        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-01", "-1.00", 1L, "Vendedor 1")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", hasSize(1)));
    }

    @Test
    void shouldReturnNotFoundWhenCorrectingUnknownSale() throws Exception {
        mockMvc.perform(put("/api/v1/sales/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-01", "10.00", 1L, "Vendedor 1")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    @Test
    void shouldReturnNotFoundForHistoryOfUnknownSale() throws Exception {
        mockMvc.perform(get("/api/v1/sales/{id}/history", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    private void correctSale(Long id, String payload) throws Exception {
        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk());
    }

    private String salePayload(String saleDate, String value, Long sellerId, String sellerName) {
        return """
            {"saleDate": "%s", "value": %s, "sellerId": %d, "sellerName": "%s"}
            """.formatted(saleDate, value, sellerId, sellerName);
    }

    private Sale saveSale(String saleDate, String value, Long sellerId) {
        return saleRepository.save(
            new Sale(LocalDate.parse(saleDate), new BigDecimal(value), sellerId, "Vendedor " + sellerId));
    }
}
