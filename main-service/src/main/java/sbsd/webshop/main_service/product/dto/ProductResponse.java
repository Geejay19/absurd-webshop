package sbsd.webshop.main_service.product.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String sku,
        String description,
        String category,
        BigDecimal price,
        int stock
) {
}