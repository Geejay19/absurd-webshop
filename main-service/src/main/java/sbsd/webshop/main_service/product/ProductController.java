package sbsd.webshop.main_service.product;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<Product> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> findById(@PathVariable Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Product> create(@RequestBody Product product) {
        product.setId(null);

        Product savedProduct = service.create(product);
        URI location = URI.create("/products/" + savedProduct.getId());

        return ResponseEntity
                .created(location)
                .body(savedProduct);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (service.findById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> replace(
            @PathVariable Long id,
            @RequestBody Product incoming
    ) {
        if (service.findById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        incoming.setId(id);
        Product savedProduct = service.create(incoming);

        return ResponseEntity.ok(savedProduct);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Product> update(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates
    ) {
        return service.findById(id)
                .map(existing -> {
                    if (updates.containsKey("name")) {
                        existing.setName((String) updates.get("name"));
                    }

                    if (updates.containsKey("price")) {
                        existing.setPrice(
                                ((Number) updates.get("price")).doubleValue()
                        );
                    }

                    if (updates.containsKey("category")) {
                        existing.setCategory(
                                (String) updates.get("category")
                        );
                    }

                    if (updates.containsKey("inStock")) {
                        existing.setInStock(
                                (Boolean) updates.get("inStock")
                        );
                    }

                    Product savedProduct = service.create(existing);
                    return ResponseEntity.ok(savedProduct);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}