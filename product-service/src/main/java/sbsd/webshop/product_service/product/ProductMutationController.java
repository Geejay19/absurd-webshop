package sbsd.webshop.product_service.product;

import jakarta.validation.Valid;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import sbsd.webshop.product_service.product.dto.CreateProductGraphQlInput;
import sbsd.webshop.product_service.product.dto.ProductResponse;

@Controller
public class ProductMutationController {

    private final ProductService products;

    public ProductMutationController(ProductService products) {
        this.products = products;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @MutationMapping
    public ProductResponse createProduct(@Argument @Valid CreateProductGraphQlInput input) {
        return products.create(input);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @MutationMapping
    public ProductResponse updateProductStock(@Argument Long id, @Argument int stock) {
        return products.updateStock(id, stock);
    }
}
