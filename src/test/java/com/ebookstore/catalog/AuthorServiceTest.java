package com.ebookstore.catalog;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.author.AuthorService;
import com.ebookstore.catalog.author.dto.AuthorRequest;
import com.ebookstore.catalog.author.dto.AuthorResponse;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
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
 * Unit tests for {@link AuthorService}.
 */
@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock private AuthorRepository authorRepository;
    @Mock private BookRepository   bookRepository;

    @InjectMocks
    private AuthorService authorService;

    private Author author;

    @BeforeEach
    void setUp() {
        author = buildAuthor("Robert C. Martin", "American");
    }

    // ── listAllAuthors ────────────────────────────────────────────────────────

    @Test
    void listAllAuthors_returnsAllAuthors() {
        when(authorRepository.findAll()).thenReturn(List.of(author));

        List<AuthorResponse> result = authorService.listAllAuthors();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Robert C. Martin");
    }

    @Test
    void listAllAuthors_emptyList_returnsEmpty() {
        when(authorRepository.findAll()).thenReturn(List.of());

        assertThat(authorService.listAllAuthors()).isEmpty();
    }

    // ── getAuthor ─────────────────────────────────────────────────────────────

    @Test
    void getAuthor_existingId_returnsAuthorResponse() {
        when(authorRepository.findById(author.getId())).thenReturn(Optional.of(author));

        AuthorResponse result = authorService.getAuthor(author.getId());

        assertThat(result.getId()).isEqualTo(author.getId());
        assertThat(result.getName()).isEqualTo("Robert C. Martin");
        assertThat(result.getNationality()).isEqualTo("American");
    }

    @Test
    void getAuthor_unknownId_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(authorRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorService.getAuthor(unknownId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Author");
    }

    // ── getAuthorBooks ────────────────────────────────────────────────────────

    @Test
    void getAuthorBooks_existingAuthor_returnsPagedBooks() {
        Category category = buildCategory("Technology");
        Book book = buildBook("Clean Code", author, category);
        when(authorRepository.existsById(author.getId())).thenReturn(true);
        when(bookRepository.findByAuthorIdAndActiveTrue(eq(author.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book)));

        PagedResponse<BookSummaryResponse> result =
                authorService.getAuthorBooks(author.getId(), PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void getAuthorBooks_unknownAuthor_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(authorRepository.existsById(unknownId)).thenReturn(false);

        assertThatThrownBy(() -> authorService.getAuthorBooks(unknownId, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Author");
    }

    // ── createAuthor ──────────────────────────────────────────────────────────

    @Test
    void createAuthor_success_returnsAuthorResponse() {
        AuthorRequest request = buildRequest("New Author", "British");
        when(authorRepository.save(any(Author.class))).thenAnswer(inv -> {
            Author a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
            return a;
        });

        AuthorResponse result = authorService.createAuthor(request);

        assertThat(result.getName()).isEqualTo("New Author");
        assertThat(result.getNationality()).isEqualTo("British");
        verify(authorRepository).save(any(Author.class));
    }

    // ── updateAuthor ──────────────────────────────────────────────────────────

    @Test
    void updateAuthor_success_updatesFields() {
        AuthorRequest request = buildRequest("Updated Name", "French");
        when(authorRepository.findById(author.getId())).thenReturn(Optional.of(author));
        when(authorRepository.save(any(Author.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthorResponse result = authorService.updateAuthor(author.getId(), request);

        assertThat(result.getName()).isEqualTo("Updated Name");
        assertThat(result.getNationality()).isEqualTo("French");
    }

    @Test
    void updateAuthor_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        AuthorRequest request = buildRequest("Ghost", "Unknown");
        when(authorRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorService.updateAuthor(unknownId, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Author");
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Author buildAuthor(String name, String nationality) {
        Author a = new Author();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setName(name);
        a.setNationality(nationality);
        return a;
    }

    private Category buildCategory(String name) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.setName(name);
        return c;
    }

    private Book buildBook(String title, Author author, Category category) {
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle(title);
        b.setIsbn("978" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        b.setPrice(new BigDecimal("29.99"));
        b.setAuthor(author);
        b.setCategory(category);
        b.setLanguage("English");
        return b;
    }

    private AuthorRequest buildRequest(String name, String nationality) {
        AuthorRequest r = new AuthorRequest();
        r.setName(name);
        r.setNationality(nationality);
        return r;
    }
}
