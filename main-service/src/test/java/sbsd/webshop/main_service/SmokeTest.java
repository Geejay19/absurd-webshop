package sbsd.webshop.main_service;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SmokeTest extends ApiIntegrationTest {

    @Test
    void rootEndpointIsAvailable() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
    }
}

