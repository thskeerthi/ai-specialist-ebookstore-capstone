package com.ebookstore.catalog;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
import com.ebookstore.catalog.category.CategoryService;
import com.ebookstore.catalog.category.dto.CategoryRequest;
import com.ebookstore.catalog.category.dto.CategoryResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CategoryService}.
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private BookRepository     bookRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category category;

    @BeforeEach
    void setUp() {
        category = buildCategory("Science Fiction");
    }

    // ── listAllCategories ─────────────────────────────────────────────────────

    @Test
    void listAllCategories_returnsAll() {
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        List<CategoryResponse> result = categoryService.listAllCategories();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Science Fiction");
    }

    @Test
    void listAllCategories_empty_returnsEmptyList() {
        when(categoryRepository.findAll()).thenReturn(List.of());

        assertThat(categoryService.listAllCategories()).isEmpty();
    }

    // ── getCategory ───────────────────────────────────────────────────────────

    @Test
    void getCategory_existingId_returnsCategoryResponse() {
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));

        CategoryResponse result = categoryService.getCategory(category.getId());

        assertThat(result.getId()).isEqualTo(category.getId());
        assertThat(result.getName()).isEqualTo("Science Fiction");
    }

    @Test
    void getCategory_unknownId_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(categoryRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategory(unknownId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    // ── getCategoryBooks ──────────────────────────────────────────────────────

    @Test
    void getCategoryBooks_existingCategory_returnsPagedBooks() {
        Author author = buildAuthor("Test Author");
        Book book = buildBook("Dune", author, category);
        when(categoryRepository.existsById(category.getId())).thenReturn(true);
        when(bookRepository.findByCategoryIdAndActiveTrue(eq(category.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book)));

        PagedResponse<BookSummaryResponse> result =
                categoryService.getCategoryBooks(category.getId(), PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("Dune");
    }

    @Test
    void getCategoryBooks_unknownCategory_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(categoryRepository.existsById(unknownId)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.getCategoryBooks(unknownId, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    // ── createCategory ────────────────────────────────────────────────────────

    @Test
    void createCategory_success_returnsCategoryResponse() {
        CategoryRequest request = buildRequest("Fantasy", "Fantasy books");
        when(categoryRepository.findByNameIgnoreCase("Fantasy")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
            return c;
        });

        CategoryResponse result = categoryService.createCategory(request);

        assertThat(result.getName()).isEqualTo("Fantasy");
        assertThat(result.getDescription()).isEqualTo("Fantasy books");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void createCategory_duplicateName_throwsBusinessRuleException() {
        CategoryRequest request = buildRequest("Science Fiction", "Duplicate");
        when(categoryRepository.findByNameIgnoreCase("Science Fiction"))
                .thenReturn(Optional.of(category));

        assertThatThrownBy(() -> categoryService.createCategory(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Category");
    }

    // ── updateCategory ────────────────────────────────────────────────────────

    @Test
    void updateCategory_success_updatesFields() {
        CategoryRequest request = buildRequest("Updated Name", "New description");
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCase("Updated Name")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse result = categoryService.updateCategory(category.getId(), request);

        assertThat(result.getName()).isEqualTo("Updated Name");
        assertThat(result.getDescription()).isEqualTo("New description");
    }

    @Test
    void updateCategory_sameNameOnSameRecord_succeeds() {
        // Updating with the same name on the same record should not throw
        CategoryRequest request = buildRequest("Science Fiction", "Updated description");
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCase("Science Fiction"))
                .thenReturn(Optional.of(category)); // same record
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> categoryService.updateCategory(category.getId(), request))
                .doesNotThrowAnyException();
    }

    @Test
    void updateCategory_nameConflict_throwsBusinessRuleException() {
        Category other = buildCategory("Other Name");
        CategoryRequest request = buildRequest("Other Name", "Conflict");
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(categoryRepository.findByNameIgnoreCase("Other Name")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> categoryService.updateCategory(category.getId(), request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Category");
    }

    @Test
    void updateCategory_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        CategoryRequest request = buildRequest("Test", null);
        when(categoryRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.updateCategory(unknownId, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Category buildCategory(String name) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.setName(name);
        return c;
    }

    private Author buildAuthor(String name) {
        Author a = new Author();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setName(name);
        return a;
    }

    private Book buildBook(String title, Author author, Category category) {
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle(title);
        b.setIsbn("978" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        b.setPrice(new BigDecimal("14.99"));
        b.setAuthor(author);
        b.setCategory(category);
        b.setLanguage("English");
        return b;
    }

    private CategoryRequest buildRequest(String name, String description) {
        CategoryRequest r = new CategoryRequest();
        r.setName(name);
        r.setDescription(description);
        return r;
    }
}
