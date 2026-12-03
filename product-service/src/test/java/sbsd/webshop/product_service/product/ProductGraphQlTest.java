package sbsd.webshop.product_service.product;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.MockMvcWebTestClient;

import sbsd.webshop.product_service.ApiIntegrationTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductGraphQlTest extends ApiIntegrationTest {

    @BeforeAll
    void seedProduct() throws Exception {
        // categoryId 1 is "Electronics", seeded on startup
        String body = """
                {
                  "name": "GraphQL Test Widget",
                  "sku": "GQL-TEST-001",
                  "description": "A product for GraphQL tests",
                  "categoryId": 1,
                  "price": 9.99,
                  "stock": 10
                }
                """;

        mvc.perform(post("/api/v1/products")
                        .with(adminAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private GraphQlTester graphQlTester() {
        return HttpGraphQlTester.builder(MockMvcWebTestClient.bindTo(mvc))
                .url("/graphql")
                .build();
    }

    @Test
    void slimQueryReturnsOnlyRequestedFields() {
        graphQlTester()
                .document("{ products { name price } }")
                .execute()
                .path("products[0].name").hasValue()
                .path("products[0].sku").pathDoesNotExist();
    }

    @Test
    void unknownFieldIsRejected() {
        graphQlTester()
                .document("{ products { name weight } }")
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors)
                        .anyMatch(error -> error.getMessage().contains("weight")));
    }

    @Test
    void filteredQueryNarrowsResults() {
        graphQlTester()
                .document("""
                        { products(filter: { nameContains: "GraphQL Test Widget" }) { name } }
                        """)
                .execute()
                .path("products[0].name").entity(String.class).isEqualTo("GraphQL Test Widget")
                .path("products[1]").pathDoesNotExist();
    }

    @Test
    void createProductWithoutTokenIsRejected() {
        graphQlTester()
                .document("""
                        mutation {
                          createProduct(input: {
                            name: "Should not exist",
                            sku: "REJECT-001",
                            categoryId: 1,
                            price: 5.0,
                            stock: 1
                          }) { id }
                        }
                        """)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors)
                        .anyMatch(error -> "UNAUTHORIZED".equals(error.getExtensions().get("classification"))));
    }

    @Test
    void deprecatedAvailableFieldMirrorsInStock() {
        graphQlTester()
                .document("{ products(filter: { nameContains: \"GraphQL Test Widget\" }) { inStock available } }")
                .execute()
                .path("products[0].inStock").entity(Boolean.class).isEqualTo(true)
                .path("products[0].available").entity(Boolean.class).isEqualTo(true);
    }
}
