package sbsd.webshop.product_service.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sbsd.webshop.product_service.category.Category;
import sbsd.webshop.product_service.category.CategoryNotFoundException;
import sbsd.webshop.product_service.category.CategoryRepository;
import sbsd.webshop.product_service.product.dto.CreateProductGraphQlInput;
import sbsd.webshop.product_service.product.dto.CreateProductRequest;
import sbsd.webshop.product_service.product.dto.PatchProductRequest;
import sbsd.webshop.product_service.product.dto.ProductResponse;
import sbsd.webshop.product_service.product.dto.UpdateProductRequest;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final CategoryRepository categories;

    public ProductService(ProductRepository repository, CategoryRepository categories) {
        this.repository = repository;
        this.categories = categories;
    }

    private Category resolveCategory(Long categoryId) {
        return categories.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
    }

    // N+1: each product triggers a separate SELECT for its category — intentional for now
    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return repository.findAll().stream().map(ProductMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findFiltered(ProductFilter filter) {
        if (filter == null) {
            return findAll();
        }

        List<Specification<Product>> specs = new ArrayList<>();

        if (filter.category() != null) {
            specs.add((root, query, cb) ->
                    cb.equal(root.join("category").get("name"), filter.category()));
        }
        if (filter.inStock() != null) {
            specs.add((root, query, cb) -> filter.inStock()
                    ? cb.greaterThan(root.get("stock"), 0)
                    : cb.equal(root.get("stock"), 0));
        }
        if (filter.minPrice() != null) {
            specs.add((root, query, cb) ->
                    cb.ge(root.get("price"), BigDecimal.valueOf(filter.minPrice())));
        }
        if (filter.maxPrice() != null) {
            specs.add((root, query, cb) ->
                    cb.le(root.get("price"), BigDecimal.valueOf(filter.maxPrice())));
        }
        if (filter.nameContains() != null) {
            specs.add((root, query, cb) ->
                    cb.like(cb.lower(root.get("name")), "%" + filter.nameContains().toLowerCase() + "%"));
        }

        Specification<Product> spec = Specification.allOf(specs);
        return repository.findAll(spec).stream().map(ProductMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductMapper.toResponse(
                repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id)));
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        Product p = ProductMapper.toEntity(request, resolveCategory(request.categoryId()));
        return ProductMapper.toResponse(repository.save(p));
    }

    @Transactional
    public ProductResponse create(CreateProductGraphQlInput input) {
        Product p = ProductMapper.toEntity(input, resolveCategory(input.categoryId()));
        return ProductMapper.toResponse(repository.save(p));
    }

    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product p = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        p.setName(request.name());
        p.setDescription(request.description());
        p.setCategory(resolveCategory(request.categoryId()));
        p.setPrice(request.price());
        p.setStock(request.stock());
        return ProductMapper.toResponse(repository.save(p));
    }

    @Transactional
    public ProductResponse patch(Long id, PatchProductRequest request) {
        Product p = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        request.name().ifPresent(p::setName);
        request.description().ifPresent(p::setDescription);
        request.categoryId().ifPresent(cid -> p.setCategory(resolveCategory(cid)));
        request.price().ifPresent(p::setPrice);
        request.stock().ifPresent(p::setStock);
        return ProductMapper.toResponse(repository.save(p));
    }

    @Transactional
    public ProductResponse updateStock(Long id, int stock) {
        Product p = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        p.setStock(stock);
        return ProductMapper.toResponse(repository.save(p));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) throw new ProductNotFoundException(id);
        repository.deleteById(id);
    }
}
