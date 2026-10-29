package sbsd.webshop.main_service.product;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import sbsd.webshop.main_service.product.dto.CreateProductRequest;
import sbsd.webshop.main_service.product.dto.ProductResponse;
import sbsd.webshop.main_service.product.dto.UpdateProductRequest;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody CreateProductRequest request) {

        ProductResponse savedProduct = service.create(request);

        URI location = URI.create(
                "/api/v1/products/" + savedProduct.id());

        return ResponseEntity
                .created(location)
                .body(savedProduct);
    }

    @PutMapping("/{id}")
    public ProductResponse replace(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request) {

        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}