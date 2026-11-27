package com.ebookstore.catalog.category;

import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.category.dto.CategoryRequest;
import com.ebookstore.catalog.category.dto.CategoryResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Business logic for category management.
 */
@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final BookRepository     bookRepository;

    public CategoryService(CategoryRepository categoryRepository, BookRepository bookRepository) {
        this.categoryRepository = categoryRepository;
        this.bookRepository     = bookRepository;
    }

    // ── Public read operations ────────────────────────────────────────────────

    /** Returns all categories. */
    @Transactional(readOnly = true)
    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAll().stream()
                .map(CategoryResponse::new)
                .toList();
    }

    /**
     * Returns a single category by ID.
     *
     * @throws ResourceNotFoundException if no category with the given ID exists
     */
    @Transactional(readOnly = true)
    public CategoryResponse getCategory(UUID id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
        return new CategoryResponse(category);
    }

    /**
     * Returns active books in the given category (paginated).
     *
     * @throws ResourceNotFoundException if no category with the given ID exists
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> getCategoryBooks(UUID categoryId, Pageable pageable) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", "id", categoryId);
        }
        return new PagedResponse<>(
                bookRepository.findByCategoryIdAndActiveTrue(categoryId, pageable)
                        .map(BookSummaryResponse::new));
    }

    // ── Admin write operations ────────────────────────────────────────────────

    /**
     * Creates a new category.
     *
     * @throws BusinessRuleException if the category name already exists
     */
    public CategoryResponse createCategory(CategoryRequest request) {
        categoryRepository.findByNameIgnoreCase(request.getName()).ifPresent(c -> {
            throw new BusinessRuleException("Category already exists: " + request.getName());
        });

        Category category = new Category();
        applyRequest(category, request);
        return new CategoryResponse(categoryRepository.save(category));
    }

    /**
     * Updates an existing category.
     *
     * @throws ResourceNotFoundException if no category with the given ID exists
     * @throws BusinessRuleException if the new name conflicts with another category
     */
    public CategoryResponse updateCategory(UUID id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        // Name uniqueness check: allow same name on the same record
        categoryRepository.findByNameIgnoreCase(request.getName()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessRuleException("Category name already in use: " + request.getName());
            }
        });

        applyRequest(category, request);
        return new CategoryResponse(categoryRepository.save(category));
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private void applyRequest(Category category, CategoryRequest request) {
        category.setName(request.getName());
        category.setDescription(request.getDescription());
    }
}
