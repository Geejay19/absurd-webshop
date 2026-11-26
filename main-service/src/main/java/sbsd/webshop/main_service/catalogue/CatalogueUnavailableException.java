package sbsd.webshop.main_service.catalogue;

// A remote call can fail where a local one never could — the Product Service
// can be slow, refuse the connection, or simply be down. Checkout fails
// loudly when this happens rather than writing an order with a guessed price.
public class CatalogueUnavailableException extends RuntimeException {
    public CatalogueUnavailableException(Long productId, Throwable cause) {
        super("Could not reach the product catalogue for product " + productId, cause);
    }
}
