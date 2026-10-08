package sbsd.webshop.main_service.product.dto;

import java.math.BigDecimal;

public record UpdateProductRequest(
        String name,
        String description,
        String category,
        BigDecimal price,
        int stock
) {}
