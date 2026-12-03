package sbsd.webshop.main_service.catalogue;

import java.math.BigDecimal;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

// main-service's own test suite should not need a live Product Service
// running — that's exactly the kind of cross-service dependency the split is
// supposed to let each side avoid. This stub takes the real CatalogueClient's
// place (@Primary) in tests, with a few fixed product ids standing in for
// what the catalogue would say.
@TestConfiguration
public class StubCatalogueConfig {

    public static final long IN_STOCK_PRODUCT_ID = 1L;
    public static final long OUT_OF_STOCK_PRODUCT_ID = 2L;

    @Bean
    @Primary
    public ProductCatalogue stubProductCatalogue() {
        return productId -> {
            if (productId == OUT_OF_STOCK_PRODUCT_ID) {
                return new ProductCatalogue.ProductInfo("Out Of Stock Widget", BigDecimal.TEN, false);
            }
            if (productId == IN_STOCK_PRODUCT_ID) {
                return new ProductCatalogue.ProductInfo("Order Test Product", BigDecimal.valueOf(5.00), true);
            }
            throw new ProductNotFoundException(productId);
        };
    }
}
