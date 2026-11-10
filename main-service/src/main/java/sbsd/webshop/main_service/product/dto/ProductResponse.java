package sbsd.webshop.main_service.product.dto;

import java.math.BigDecimal;

import sbsd.webshop.main_service.category.dto.CategoryResponse;

public record ProductResponse(
        Long id,
        String name,
        String sku,
        String description,
        CategoryResponse category,
        BigDecimal price,
        int stock
) {}

