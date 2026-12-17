package com.lucas.salesapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiServerUrlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    /** Sem isso, o Swagger aberto em HTTPS chama a API por HTTP e o navegador bloqueia a requisição. */
    @Test
    void shouldUsePublicHttpsAddressInformedByProxy() throws Exception {
        mockMvc.perform(get("/v3/api-docs")
                .header("X-Forwarded-Proto", "https")
                .header("X-Forwarded-Host", "demo.example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.servers[0].url").value("https://demo.example.com"));
    }
}
