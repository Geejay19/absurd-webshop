package sbsd.webshop.main_service.catalogue;

import org.springframework.graphql.client.HttpGraphQlClient;
import org.springframework.stereotype.Service;

// The real, GraphQL-backed implementation of ProductCatalogue. It asks the
// Product Service for only the fields an order actually needs — name (to
// display on the order line), price (the authoritative price, never trusted
// from the client) and inStock — not the whole product. Smaller requests mean
// less of the Product Service's schema this service depends on, which is what
// keeps the two services loosely coupled.
@Service
public class CatalogueClient implements ProductCatalogue {

    private static final String QUERY = """
            query($id: ID!) {
              product(id: $id) {
                name
                price
                inStock
              }
            }
            """;

    private final HttpGraphQlClient client;

    public CatalogueClient(HttpGraphQlClient client) {
        this.client = client;
    }

    @Override
    public ProductInfo fetchForOrder(Long productId) {
        ProductInfo info;
        try {
            info = client.document(QUERY)
                    .variable("id", productId)
                    .retrieve("product")
                    .toEntity(ProductInfo.class)
                    .block(); // checkout needs the answer before it can continue
        } catch (RuntimeException e) {
            // A remote call can fail where a local repository lookup never
            // could — the Product Service may be down, slow, or refusing
            // the connection. Fail loudly rather than guess.
            throw new CatalogueUnavailableException(productId, e);
        }

        if (info == null) {
            throw new ProductNotFoundException(productId);
        }
        return info;
    }
}
