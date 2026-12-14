package Glocery.services;

import Glocery.model.Category;
import Glocery.repository.CategoryRepository;
import Glocery.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public List<Category> getCategories(String q) {
        if (q == null || q.trim().isEmpty()) {
            return categoryRepository.findAllByOrderByCreatedAtDesc();
        }
        return categoryRepository.findByNameContainingIgnoreCaseOrderByCreatedAtDesc(q.trim());
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found"));
    }

    public void createCategory(String name, String description, String status) {
        String cleanedName = name == null ? "" : name.trim();
        if (cleanedName.isEmpty()) {
            throw new IllegalArgumentException("Category name is required");
        }
        if (categoryRepository.existsByNameIgnoreCase(cleanedName)) {
            throw new IllegalArgumentException("Category name already exists");
        }
        Category category = new Category();
        category.setName(cleanedName);
        category.setDescription(description == null ? "" : description.trim());
        category.setStatus(normalizeStatus(status));
        category.setCreatedAt(LocalDateTime.now());
        category.setUpdatedAt(LocalDateTime.now());
        categoryRepository.save(category);
    }

    public void updateCategory(Long id, String name, String description, String status) {
        Category category = getCategoryById(id);
        String cleanedName = name == null ? "" : name.trim();
        if (cleanedName.isEmpty()) {
            throw new IllegalArgumentException("Category name is required");
        }
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(cleanedName, id)) {
            throw new IllegalArgumentException("Category name already exists");
        }
        category.setName(cleanedName);
        category.setDescription(description == null ? "" : description.trim());
        category.setStatus(normalizeStatus(status));
        category.setUpdatedAt(LocalDateTime.now());
        categoryRepository.save(category);
    }

    public void deleteCategory(Long id) {
        Category category = getCategoryById(id);
        long productCount = productRepository.countByCategoryId(id);
        if (productCount > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete category: it is used by " + productCount + " product(s).");
        }
        categoryRepository.delete(category);
    }

    public long getTotalCategories() {
        return categoryRepository.count();
    }

    public long getActiveCategories() {
        return categoryRepository.countByStatusIgnoreCase("ACTIVE");
    }

    private String normalizeStatus(String status) {
        if ("INACTIVE".equalsIgnoreCase(status)) {
            return "INACTIVE";
        }
        return "ACTIVE";
    }
}
