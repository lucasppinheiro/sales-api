package com.lucas.salesapi.controller;

import com.lucas.salesapi.integration.TestDatabase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestDatabase.clear(jdbcTemplate);
    }

    @Test
    void shouldCreateProductAndReturnItFromLocation() throws Exception {
        String location = createProduct(" Teclado ", "249.90")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", matchesPattern("/api/v1/products/\\d+")))
            .andExpect(jsonPath("$.name").value("Teclado"))
            .andExpect(jsonPath("$.price").value(249.90))
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.name").value("Teclado"))
            .andExpect(jsonPath("$.price").value(249.90));
    }

    @Test
    void shouldListProductsByNameInPages() throws Exception {
        createProduct("Teclado", "249.90");
        createProduct("Cabo", "19.90");
        createProduct("Mouse", "99.90");

        mockMvc.perform(get("/api/v1/products").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].name", contains("Cabo", "Mouse")))
            .andExpect(jsonPath("$.totalElements").value(3));
        mockMvc.perform(get("/api/v1/products").param("size", "2").param("page", "1"))
            .andExpect(jsonPath("$.content[*].name", contains("Teclado")));
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        String location = createProduct("Teclado", "249.90").andReturn().getResponse().getHeader("Location");

        mockMvc.perform(put(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Teclado sem fio\", \"price\": 279.90}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Teclado sem fio"))
            .andExpect(jsonPath("$.price").value(279.90));

        mockMvc.perform(get(location)).andExpect(jsonPath("$.price").value(279.90));
    }

    @Test
    void shouldRejectInvalidProduct() throws Exception {
        createProduct(" ", "0")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", containsInAnyOrder(
                "name: O nome do produto deve ser informado.",
                "price: O preco do produto deve ser maior que zero.")));
        createProduct("a".repeat(121), "10.999")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", containsInAnyOrder(
                "name: O nome do produto deve possuir no maximo 120 caracteres.",
                "price: O preco do produto deve ser de ate 9999999.99, com no maximo 2 casas decimais.")));
        createProduct("Caro demais", "10000000.00").andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/products/{id}", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Produto nao encontrado: 999999"));
        mockMvc.perform(put("/api/v1/products/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Teclado\", \"price\": 249.90}"))
            .andExpect(status().isNotFound());
    }

    private ResultActions createProduct(String name, String price) throws Exception {
        return mockMvc.perform(post("/api/v1/products")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\": \"" + name + "\", \"price\": " + price + "}"));
    }
}
