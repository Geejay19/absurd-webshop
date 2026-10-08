package sbsd.webshop.main_service.product;

import java.util.List;

import org.springframework.stereotype.Service;

import sbsd.webshop.main_service.product.dto.CreateProductRequest;
import sbsd.webshop.main_service.product.dto.ProductResponse;
import sbsd.webshop.main_service.product.dto.UpdateProductRequest;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<ProductResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    public ProductResponse findById(Long id) {
        Product product = repository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        return ProductMapper.toResponse(product);
    }

    public ProductResponse create(CreateProductRequest request) {
        Product product = ProductMapper.toEntity(request);
        Product saved = repository.save(product);

        return ProductMapper.toResponse(saved);
    }

    public ProductResponse update(Long id, UpdateProductRequest request) {

        Product product = repository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setStock(request.stock());

        Product saved = repository.save(product);

        return ProductMapper.toResponse(saved);
    }

    public void delete(Long id) {

        if (!repository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }

        repository.deleteById(id);
    }
}