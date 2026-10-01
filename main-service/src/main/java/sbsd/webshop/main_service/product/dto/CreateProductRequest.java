package sbsd.webshop.main_service.product.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(

        @NotBlank
        @Size(max = 120)
        String name,

        @NotBlank
        @Size(max = 40)
        String sku,

        @Size(max = 2000)
        String description,

        @NotBlank
        @Size(max = 60)
        String category,

        @NotNull
        @Positive
        BigDecimal price,

        @PositiveOrZero
        int stock
) {
}