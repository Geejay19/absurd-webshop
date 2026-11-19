package sbsd.webshop.main_service.product;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import sbsd.webshop.main_service.product.dto.ProductResponse;

@Controller
public class ProductGraphQlController {

    private final ProductService products;

    public ProductGraphQlController(ProductService products) {
        this.products = products;
    }

    @QueryMapping
    public List<ProductResponse> products(@Argument ProductFilter filter) {
        return products.findFiltered(filter);
    }

    @QueryMapping
    public ProductResponse product(@Argument Long id) {
        try {
            return products.findById(id);
        } catch (ProductNotFoundException e) {
            return null;
        }
    }

    @SchemaMapping(typeName = "Product", field = "category")
    public String category(ProductResponse product) {
        return product.category().name();
    }

    @SchemaMapping(typeName = "Product", field = "inStock")
    public boolean inStock(ProductResponse product) {
        return product.stock() > 0;
    }
}