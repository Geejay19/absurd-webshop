package sbsd.webshop.main_service.order;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import sbsd.webshop.main_service.ApiIntegrationTest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderEndpointTest extends ApiIntegrationTest {

    private Long productId;
    private Long orderId;
    private String user1Token;
    private String user2Token;

    @BeforeAll
    void setUp() throws Exception {
        // Create a product as admin to order
        String productBody = """
                {
                  "name": "Order Test Product",
                  "sku": "ORD-TEST-001",
                  "categoryId": 1,
                  "price": 5.00,
                  "stock": 100
                }
                """;
        String location = mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productBody)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        productId = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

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
