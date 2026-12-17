package com.lucas.salesapi.controller;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.integration.TestDatabase;
import com.lucas.salesapi.repository.SaleHistoryRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SellerRepository;
import com.lucas.salesapi.service.SaleService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private SaleService saleService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Seller ana;
    private Seller marina;

    @BeforeEach
    void setUp() {
        TestDatabase.clear(jdbcTemplate);
        ana = sellerRepository.save(new Seller("Ana"));
        marina = sellerRepository.save(new Seller("Marina"));
    }

    @Test
    void shouldCreateSaleSuccessfully() throws Exception {
        String payload = salePayload("2024-03-10", "1200.50", marina);

        mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", matchesPattern("/api/v1/sales/\\d+")))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.saleDate").value("2024-03-10"))
            .andExpect(jsonPath("$.value").value(1200.50))
            .andExpect(jsonPath("$.sellerId").value(marina.getId()))
            .andExpect(jsonPath("$.sellerName").value("Marina"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldRejectInvalidPayload() throws Exception {
        String payload = "{"
            + "\"saleDate\":\"2099-03-20\","
            + "\"value\":0"
            + "}";

        mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", hasSize(3)));
    }

    @Test
    void shouldReturnCreatedSaleFromLocationHeader() throws Exception {
        String payload = salePayload("2024-03-10", "1200.50", marina);

        String location = mockMvc.perform(post("/api/v1/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saleDate").value("2024-03-10"))
            .andExpect(jsonPath("$.value").value(1200.50))
            .andExpect(jsonPath("$.sellerId").value(marina.getId()))
            .andExpect(jsonPath("$.sellerName").value("Marina"));
    }

    @Test
    void shouldReturnNotFoundWhenSaleDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/sales/{id}", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    @Test
    void shouldRejectSaleWithUnknownSeller() throws Exception {
        String payload = """
            {"saleDate": "2026-03-01", "value": 10.00, "sellerId": 999999}
            """;

        mockMvc.perform(post("/api/v1/sales").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Vendedor nao encontrado: 999999"));
        assertEquals(0, saleRepository.count());
    }

    @Test
    void shouldListSalesFromNewestToOldestInPages() throws Exception {
        saveSale("2026-03-01", "10.00", ana);
        saveSale("2026-03-03", "30.00", ana);
        saveSale("2026-03-02", "20.00", marina);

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
        saveSale("2026-03-01", "10.00", ana);
        saveSale("2026-03-01", "20.00", ana);

        mockMvc.perform(get("/api/v1/sales"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(20.00, 10.00)));
    }

    @Test
    void shouldFilterSalesByPeriodIncludingBothLimits() throws Exception {
        saveSale("2026-02-28", "10.00", ana);
        saveSale("2026-03-01", "20.00", ana);
        saveSale("2026-03-31", "30.00", ana);
        saveSale("2026-04-01", "40.00", ana);

        mockMvc.perform(get("/api/v1/sales").param("startDate", "2026-03-01").param("endDate", "2026-03-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(30.00, 20.00)));
    }

    @Test
    void shouldFilterSalesBySeller() throws Exception {
        saveSale("2026-03-01", "10.00", ana);
        saveSale("2026-03-01", "20.00", marina);

        mockMvc.perform(get("/api/v1/sales").param("sellerId", marina.getId().toString()))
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
        Long id = saveSale("2026-03-01", "10.00", ana).getId();

        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-02", "15.50", marina)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.saleDate").value("2026-03-02"))
            .andExpect(jsonPath("$.value").value(15.50))
            .andExpect(jsonPath("$.sellerId").value(marina.getId()))
            .andExpect(jsonPath("$.sellerName").value("Marina"));

        mockMvc.perform(get("/api/v1/sales/{id}", id))
            .andExpect(jsonPath("$.value").value(15.50));
    }

    @Test
    void shouldKeepPreviousDataInHistoryWhenSaleIsCorrected() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        correctSale(id, salePayload("2026-03-02", "15.50", marina));
        correctSale(id, salePayload("2026-03-02", "18.00", marina));

        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].action", contains("CORRECTION", "CORRECTION")))
            .andExpect(jsonPath("$[0].changedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].previous.saleDate").value("2026-03-01"))
            .andExpect(jsonPath("$[0].previous.value").value(10.00))
            .andExpect(jsonPath("$[0].previous.sellerId").value(ana.getId()))
            .andExpect(jsonPath("$[0].previous.sellerName").value("Ana"))
            .andExpect(jsonPath("$[1].previous.value").value(15.50));
    }

    @Test
    void shouldKeepSellerNameFromThatTimeInHistory() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        correctSale(id, salePayload("2026-03-01", "15.50", ana));
        ana.rename("Ana Ribeiro");
        sellerRepository.save(ana);

        mockMvc.perform(get("/api/v1/sales/{id}", id))
            .andExpect(jsonPath("$.sellerName").value("Ana Ribeiro"));
        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(jsonPath("$[0].previous.sellerName").value("Ana"));
    }

    @Test
    void shouldNotRecordHistoryWhenCorrectionChangesNothing() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        correctSale(id, salePayload("2026-03-01", "10.0", ana));

        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldRejectCorrectionWithInvalidData() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();

        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-01", "-1.00", ana)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", hasSize(1)));
    }

    @Test
    void shouldReturnNotFoundWhenCorrectingUnknownSale() throws Exception {
        mockMvc.perform(put("/api/v1/sales/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-01", "10.00", ana)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    @Test
    void shouldReturnNotFoundForHistoryOfUnknownSale() throws Exception {
        mockMvc.perform(get("/api/v1/sales/{id}/history", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Venda nao encontrada: 999999"));
    }

    @Test
    void shouldCancelSaleKeepingItAvailable() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();

        cancelSale(id, " Cliente desistiu ")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/sales/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.value").value(10.00));

        mockMvc.perform(get("/api/v1/sales/{id}/history", id))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].action").value("CANCELLATION"))
            .andExpect(jsonPath("$[0].reason").value("Cliente desistiu"));
    }

    @Test
    void shouldRequireReasonToCancelSale() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();

        cancelSale(id, " ")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", contains("reason: O motivo do cancelamento deve ser informado.")));
    }

    @Test
    void shouldRejectCancellingSaleTwice() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        cancelSale(id, "Cliente desistiu").andExpect(status().isOk());

        cancelSale(id, "Outro motivo")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.message").value("A venda " + id + " esta cancelada e nao pode ser alterada."));
    }

    @Test
    void shouldRejectCorrectingCancelledSale() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        cancelSale(id, "Cliente desistiu").andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(salePayload("2026-03-01", "20.00", ana)))
            .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnNotFoundWhenCancellingUnknownSale() throws Exception {
        cancelSale(999999L, "Cliente desistiu").andExpect(status().isNotFound());
    }

    @Test
    void shouldFilterSalesByStatus() throws Exception {
        Long cancelled = saveSale("2026-03-01", "10.00", ana).getId();
        saveSale("2026-03-01", "20.00", ana);
        cancelSale(cancelled, "Cliente desistiu").andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/sales").param("status", "CANCELLED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].value", contains(10.00)));
        mockMvc.perform(get("/api/v1/sales").param("status", "ACTIVE"))
            .andExpect(jsonPath("$.content[*].value", contains(20.00)));
        mockMvc.perform(get("/api/v1/sales"))
            .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldCancelOnlyOnceWhenRequestsAreSimultaneous() throws Exception {
        Long id = saveSale("2026-03-01", "10.00", ana).getId();
        TransactionTemplate firstRequest = new TransactionTemplate(transactionManager);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Integer> secondStatus = firstRequest.execute(transaction -> {
                saleService.cancelSale(id, new CancelSaleRequest("Primeiro"));
                saleHistoryRepository.flush();
                Future<Integer> pending = executor.submit(
                    () -> cancelSale(id, "Segundo").andReturn().getResponse().getStatus());
                // A segunda requisição precisa esperar a primeira terminar.
                assertThrows(TimeoutException.class, () -> pending.get(500, TimeUnit.MILLISECONDS));
                return pending;
            });

            assertEquals(409, secondStatus.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, saleHistoryRepository.findBySaleIdOrderById(id).size());
    }

    private ResultActions cancelSale(Long id, String reason) throws Exception {
        return mockMvc.perform(post("/api/v1/sales/{id}/cancel", id)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"reason\": \"" + reason + "\"}"));
    }

    private void correctSale(Long id, String payload) throws Exception {
        mockMvc.perform(put("/api/v1/sales/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk());
    }

    private String salePayload(String saleDate, String value, Seller seller) {
        return """
            {"saleDate": "%s", "value": %s, "sellerId": %d}
            """.formatted(saleDate, value, seller.getId());
    }

    private Sale saveSale(String saleDate, String value, Seller seller) {
        return saleRepository.save(new Sale(LocalDate.parse(saleDate), new BigDecimal(value), seller));
    }
}
