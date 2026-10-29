package sbsd.webshop.main_service.category;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import sbsd.webshop.main_service.category.dto.CategoryResponse;
import sbsd.webshop.main_service.category.dto.CreateCategoryRequest;
import sbsd.webshop.main_service.category.dto.UpdateCategoryRequest;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        return service.findAll()
                .stream()
                .map(CategoryMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public CategoryResponse getById(
            @PathVariable Long id
    ) {
        Category category = service.findById(id);
        return CategoryMapper.toResponse(category);
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            @jakarta.validation.Valid @RequestBody CreateCategoryRequest request
    ) {
        Category savedCategory = service.create(request);

        CategoryResponse response =
                CategoryMapper.toResponse(savedCategory);

        URI location = URI.create(
                "/api/v1/categories/" + savedCategory.getId()
        );

        return ResponseEntity
                .created(location)
                .body(response);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody UpdateCategoryRequest request
    ) {
        Category updatedCategory =
                service.update(id, request);

        return CategoryMapper.toResponse(updatedCategory);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id
    ) {
        service.delete(id);

        return ResponseEntity
                .noContent()
                .build();
    }
}
