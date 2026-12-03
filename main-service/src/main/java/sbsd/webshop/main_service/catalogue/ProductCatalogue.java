package sbsd.webshop.main_service.catalogue;

import java.math.BigDecimal;

// The seam where the order code used to reach straight into the Product
// entity/repository (same JVM, same database). After the split, that lookup
// is a network call to the Product Service's GraphQL API instead — this
// interface is what the rest of main-service depends on, so a test double can
// stand in without a live Product Service running.
public interface ProductCatalogue {

    ProductInfo fetchForOrder(Long productId);

    record ProductInfo(String name, BigDecimal price, boolean inStock) {}
}
