package sbsd.webshop.main_service.order;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import sbsd.webshop.main_service.ApiIntegrationTest;
import sbsd.webshop.main_service.catalogue.StubCatalogueConfig;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderEndpointTest extends ApiIntegrationTest {

    // The product no longer lives in this service — it's main-service's job to
    // CALL the (stubbed, in tests) Product Service, not to create products
    // itself. These ids are what StubCatalogueConfig answers for.
    private Long productId;
    private Long orderId;
    private String user1Token;
    private String user2Token;

    @BeforeAll
    void setUp() throws Exception {
        productId = StubCatalogueConfig.IN_STOCK_PRODUCT_ID;

        // Register two users
        user1Token = registerAndLogin("orderuser1", "password123");
        user2Token = registerAndLogin("orderuser2", "password123");

        // Create an order as user1
        String orderBody = """
                {"lines":[{"productId":%d,"quantity":2}]}
                """.formatted(productId);
        String orderLocation = mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        orderId = Long.parseLong(orderLocation.substring(orderLocation.lastIndexOf('/') + 1));
    }

    // --- happy path ---

    @Test
    void createOrderAsUserReturns201() throws Exception {
        String body = """
                {"lines":[{"productId":%d,"quantity":1}]}
                """.formatted(productId);
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.lines[0].productId").value(productId));
    }

    @Test
    void getOwnOrderReturns200() throws Exception {
        mvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));
    }

    @Test
    void listOwnOrdersReturns200() throws Exception {
        mvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void placedOrderDefaultsToPending() throws Exception {
        mvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void filterByStatusReturnsOnlyMatchingOrders() throws Exception {
        mvc.perform(get("/api/v1/orders?status=PENDING")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].status").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("PENDING"))));
    }

    @Test
    void filterByStatusWithNoMatchesReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/v1/orders?status=SHIPPED")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void filterBySinceInTheFutureReturnsEmptyList() throws Exception {
        mvc.perform(get("/api/v1/orders?since=2999-01-01T00:00:00Z")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void filterByInvalidStatusReturns400() throws Exception {
        mvc.perform(get("/api/v1/orders?status=BANANA")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listOnlyReturnsAuthenticatedUsersOwnOrders() throws Exception {
        mvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username").value(
                        org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.not("orderuser1"))));
    }

    // --- edge cases ---

    @Test
    void createOrderWithoutAuthReturns401() throws Exception {
        String body = """
                {"lines":[{"productId":%d,"quantity":1}]}
                """.formatted(productId);
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getOtherUsersOrderReturns404() throws Exception {
        // Privacy: ownership mismatch returns 404, not 403, to prevent probing
        // (the Bruno request for this case asserts the same thing)
        mvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());
    }

    @Test
    void getNonExistentOrderReturns404() throws Exception {
        mvc.perform(get("/api/v1/orders/999999")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isNotFound());
    }

    @Test
    void createOrderWithInvalidProductIdReturns404() throws Exception {
        String body = """
                {"lines":[{"productId":999999,"quantity":1}]}
                """;
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isNotFound());
    }

    @Test
    void createOrderForOutOfStockProductReturns400() throws Exception {
        String body = """
                {"lines":[{"productId":%d,"quantity":1}]}
                """.formatted(StubCatalogueConfig.OUT_OF_STOCK_PRODUCT_ID);
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void placedOrderRecordsAuthoritativePriceFromCatalogue() throws Exception {
        String body = """
                {"lines":[{"productId":%d,"quantity":1}]}
                """.formatted(StubCatalogueConfig.IN_STOCK_PRODUCT_ID);
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[0].unitPrice").value(5.00));
    }

    @Test
    void createOrderWithInvalidQuantityReturns400() throws Exception {
        String body = """
                {"lines":[{"productId":%d,"quantity":0}]}
                """.formatted(productId);
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrderWithEmptyLinesReturns400() throws Exception {
        String body = """
                {"lines":[]}
                """;
        mvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isBadRequest());
    }
}
