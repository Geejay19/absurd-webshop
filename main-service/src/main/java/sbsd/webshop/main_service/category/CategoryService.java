package sbsd.webshop.main_service.category;

import java.util.List;

import org.springframework.stereotype.Service;

import sbsd.webshop.main_service.category.dto.CreateCategoryRequest;
import sbsd.webshop.main_service.category.dto.UpdateCategoryRequest;

@Service
public class CategoryService {

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public List<Category> findAll() {
        return repository.findAll();
    }

    public Category findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }

    public Category create(
            CreateCategoryRequest request
    ) {
        Category category =
                CategoryMapper.toEntity(request);

        return repository.save(category);
    }

    public Category update(
            Long id,
            UpdateCategoryRequest request
    ) {
        Category category = repository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));

        category.setName(request.name());
        category.setDescription(request.description());
        category.setActive(request.active());

        return repository.save(category);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
