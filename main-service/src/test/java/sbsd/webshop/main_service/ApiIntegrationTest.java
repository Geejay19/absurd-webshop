package sbsd.webshop.main_service;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import sbsd.webshop.main_service.catalogue.StubCatalogueConfig;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// StubCatalogueConfig replaces the real, network-calling CatalogueClient with
// a fixed stub (@Primary) — main-service's tests run without a live Product
// Service, exactly as the two services are meant to be independently testable.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Import(StubCatalogueConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    protected String loginAs(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);

        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }

    protected String adminToken() throws Exception {
        return loginAs("admin", "admin-please-change");
    }

    protected String registerAndLogin(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        return loginAs(username, password);
    }
}

