package sbsd.webshop.product_service;

import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// product-service has no login endpoint — it authenticates its single admin
// user with HTTP Basic (see SecurityConfig), independent of main-service's
// JWT/User system. Tests authenticate the same way a real admin client would.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    protected RequestPostProcessor adminAuth() {
        return SecurityMockMvcRequestPostProcessors.httpBasic("admin", "admin");
    }
}
