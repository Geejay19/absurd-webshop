package sbsd.webshop.product_service.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

        @NotBlank
        @Size(max = 80)
        String name,

        @Size(max = 1000)
        String description,

        boolean active
) {
}
