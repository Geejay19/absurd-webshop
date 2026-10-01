package sbsd.webshop.main_service.category.dto;

public record CategoryResponse(
        Long id,
        String name,
        String description,
        boolean active
) {
}