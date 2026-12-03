package sbsd.webshop.product_service.product;

public record ProductFilter(
        String category,
        Boolean inStock,
        Double minPrice,
        Double maxPrice,
        String nameContains) {
}
