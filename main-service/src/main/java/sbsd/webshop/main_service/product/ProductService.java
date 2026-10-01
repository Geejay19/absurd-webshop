package sbsd.webshop.main_service.product;

import java.util.List;

import org.springframework.stereotype.Service;

import sbsd.webshop.main_service.product.dto.CreateProductRequest;
import sbsd.webshop.main_service.product.dto.UpdateProductRequest;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> findAll() {
        return repository.findAll();
    }

    public Product findById(Long id) {
        return repository.findById(id)
                .orElseThrow();
    }

    public Product create(CreateProductRequest request) {
        Product product = ProductMapper.toEntity(request);
        return repository.save(product);
    }

    public Product update(Long id, UpdateProductRequest request) {
        Product product = repository.findById(id)
                .orElseThrow();

        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setStock(request.stock());

        return repository.save(product);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}