package sbsd.webshop.product_service.product.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateProductGraphQlInput(

        @NotBlank
        @Size(max = 120)
        String name,

        @NotBlank
        @Size(max = 40)
        String sku,

        @Size(max = 2000)
        String description,

        @NotNull
        @Positive
        Long categoryId,

        @NotNull
        @Positive
        BigDecimal price,

        @PositiveOrZero
        int stock
) {}
