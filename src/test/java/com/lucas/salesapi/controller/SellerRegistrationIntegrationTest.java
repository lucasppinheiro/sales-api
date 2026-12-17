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
class SellerRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestDatabase.clear(jdbcTemplate);
    }

    @Test
    void shouldCreateSellerAndReturnItFromLocation() throws Exception {
        String location = createSeller(" Ana Ribeiro ")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", matchesPattern("/api/v1/vendors/\\d+")))
            .andExpect(jsonPath("$.name").value("Ana Ribeiro"))
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.name").value("Ana Ribeiro"));
    }

    @Test
    void shouldListSellersByNameInPages() throws Exception {
        createSeller("Carla");
        createSeller("Ana");
        createSeller("Bruno");

        mockMvc.perform(get("/api/v1/vendors").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].name", contains("Ana", "Bruno")))
            .andExpect(jsonPath("$.totalElements").value(3));
        mockMvc.perform(get("/api/v1/vendors").param("size", "2").param("page", "1"))
            .andExpect(jsonPath("$.content[*].name", contains("Carla")));
    }

    @Test
    void shouldUpdateSellerName() throws Exception {
        String location = createSeller("Carla Souza").andReturn().getResponse().getHeader("Location");

        mockMvc.perform(put(location)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Carla Souza Lima\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Carla Souza Lima"));

        mockMvc.perform(get(location)).andExpect(jsonPath("$.name").value("Carla Souza Lima"));
    }

    @Test
    void shouldRejectSellerWithoutName() throws Exception {
        createSeller(" ")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", contains("name: O nome do vendedor deve ser informado.")));
    }

    @Test
    void shouldRejectSellerNameLongerThanColumn() throws Exception {
        createSeller("a".repeat(121))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details", contains(
                "name: O nome do vendedor deve possuir no maximo 120 caracteres.")));
    }

    @Test
    void shouldReturnNotFoundWhenSellerDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/vendors/{id}", 999999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Vendedor nao encontrado: 999999"));
        mockMvc.perform(put("/api/v1/vendors/{id}", 999999)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Ana\"}"))
            .andExpect(status().isNotFound());
    }

    private ResultActions createSeller(String name) throws Exception {
        return mockMvc.perform(post("/api/v1/vendors")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\": \"" + name + "\"}"));
    }
}
