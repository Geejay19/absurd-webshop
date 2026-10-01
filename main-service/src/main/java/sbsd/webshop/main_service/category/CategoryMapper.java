package sbsd.webshop.main_service.category;

import sbsd.webshop.main_service.category.dto.CategoryResponse;
import sbsd.webshop.main_service.category.dto.CreateCategoryRequest;

public final class CategoryMapper {

    private CategoryMapper() {
    }

    public static Category toEntity(
            CreateCategoryRequest request
    ) {
        Category category = new Category();

        category.setName(request.name());
        category.setDescription(request.description());
        category.setActive(request.active());

        return category;
    }

    public static CategoryResponse toResponse(
            Category category
    ) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive()
        );
    }
}