package sbsd.webshop.product_service.product;

import sbsd.webshop.product_service.category.Category;
import sbsd.webshop.product_service.category.dto.CategoryResponse;
import sbsd.webshop.product_service.product.dto.CreateProductGraphQlInput;
import sbsd.webshop.product_service.product.dto.CreateProductRequest;
import sbsd.webshop.product_service.product.dto.ProductResponse;

public class ProductMapper {

    public static Product toEntity(CreateProductRequest request, Category category) {
        Product p = new Product();
        p.setName(request.name());
        p.setSku(request.sku());
        p.setDescription(request.description());
        p.setCategory(category);
        p.setPrice(request.price());
        p.setStock(request.stock());
        return p;
    }

    public static Product toEntity(CreateProductGraphQlInput input, Category category) {
        Product p = new Product();
        p.setName(input.name());
        p.setSku(input.sku());
        p.setDescription(input.description());
        p.setCategory(category);
        p.setPrice(input.price());
        p.setStock(input.stock());
        return p;
    }

    public static ProductResponse toResponse(Product product) {
        Category cat = product.getCategory();
        CategoryResponse categoryResponse = new CategoryResponse(
                cat.getId(), cat.getName(), cat.getDescription(), cat.isActive()
        );
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getDescription(),
                categoryResponse,
                product.getPrice(),
                product.getStock()
        );
    }
}
