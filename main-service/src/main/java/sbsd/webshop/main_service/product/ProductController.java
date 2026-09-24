package sbsd.webshop.main_service.product;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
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

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final Map<Long, Product> products = new HashMap<>();
    private long nextId = 1;

    @PostConstruct
    public void seedProducts() {
        Product hat = new Product(
                "Slightly used wizard hat",
                35.50,
                "apparel",
                true
        );

        hat.setId(nextId++);
        products.put(hat.getId(), hat);

        Product silence = new Product(
                "A jar of bottled silence",
                12.00,
                "novelty",
                true
        );

        silence.setId(nextId++);
        products.put(silence.getId(), silence);
    }

    @GetMapping
    public List<Product> findAll() {
        return new ArrayList<>(products.values());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> findById(@PathVariable Long id) {
        Product found = products.get(id);

        if (found != null) {
            return ResponseEntity.ok(found);
        }

        return ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<Product> create(@RequestBody Product product) {
        product.setId(nextId++);
        products.put(product.getId(), product);

        URI location = URI.create("/products/" + product.getId());

        return ResponseEntity.created(location).body(product);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        products.remove(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> replace(
            @PathVariable Long id,
            @RequestBody Product incoming
    ) {
        if (!products.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }

        incoming.setId(id);
        products.put(id, incoming);

        return ResponseEntity.ok(incoming);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Product> update(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates
    ) {
        Product existing = products.get(id);

        if (existing == null) {
            return ResponseEntity.notFound().build();
        }

        if (updates.containsKey("name")) {
            existing.setName((String) updates.get("name"));
        }

        if (updates.containsKey("price")) {
            existing.setPrice(
                    ((Number) updates.get("price")).doubleValue()
            );
        }

        if (updates.containsKey("category")) {
            existing.setCategory((String) updates.get("category"));
        }

        if (updates.containsKey("inStock")) {
            existing.setInStock((Boolean) updates.get("inStock"));
        }

        return ResponseEntity.ok(existing);
    }
}