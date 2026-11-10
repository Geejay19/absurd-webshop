package sbsd.webshop.main_service.product;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import sbsd.webshop.main_service.ApiIntegrationTest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductEndpointTest extends ApiIntegrationTest {

    private Long createdProductId;

    @BeforeAll
    void setUp() throws Exception {
        // categoryId 1 is "Electronics", seeded on startup
        String body = """
                {
                  "name": "Test Widget",
                  "sku": "TEST-001",
                  "description": "A test product",
                  "categoryId": 1,
                  "price": 9.99,
                  "stock": 10
                }
                """;

        String location = mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");

        createdProductId = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    // --- happy path ---

    @Test
    void listProductsIsPublic() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());
    }

    @Test
    void createProductAsAdminReturns201() throws Exception {
        String body = """
                {
                  "name": "Admin Product",
                  "sku": "ADMIN-001",
                  "description": "Created by admin",
                  "categoryId": 1,
                  "price": 19.99,
                  "stock": 5
                }
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.category.id").value(1));
    }

    @Test
    void getProductByIdReturns200() throws Exception {
        mvc.perform(get("/api/v1/products/" + createdProductId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdProductId))
                .andExpect(jsonPath("$.category").isMap());
    }

    @Test
    void updateProductAsAdminReturns200() throws Exception {
        String body = """
                {
                  "name": "Updated Widget",
                  "description": "Updated description",
                  "categoryId": 1,
                  "price": 14.99,
                  "stock": 20
                }
                """;
        mvc.perform(put("/api/v1/products/" + createdProductId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Widget"));
    }

    @Test
    void deleteProductAsAdminReturns204() throws Exception {
        String body = """
                {"name":"To Delete","sku":"DEL-001","categoryId":1,"price":1.00,"stock":1}
                """;
        String location = mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        Long deleteId = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        mvc.perform(delete("/api/v1/products/" + deleteId)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNoContent());
    }

    // --- edge cases ---

    @Test
    void createProductWithoutAuthReturns401() throws Exception {
        String body = """
                {"name":"No Auth","sku":"NOAUTH-1","categoryId":1,"price":1.00,"stock":1}
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createProductAsUserRoleReturns403() throws Exception {
        String userToken = registerAndLogin("reguser", "password123");
        String body = """
                {"name":"User Attempt","sku":"USER-001","categoryId":1,"price":1.00,"stock":1}
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void createProductWithInvalidCategoryIdReturns404() throws Exception {
        String body = """
                {"name":"Bad Category","sku":"BADCAT-001","categoryId":99999,"price":1.00,"stock":1}
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createProductWithDuplicateSkuReturns409() throws Exception {
        String body = """
                {"name":"Original SKU","sku":"DUP-SKU-001","categoryId":1,"price":1.00,"stock":1}
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isCreated());

        String duplicate = """
                {"name":"Duplicate SKU","sku":"DUP-SKU-001","categoryId":1,"price":2.00,"stock":2}
                """;
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicate)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isConflict());
    }
}

