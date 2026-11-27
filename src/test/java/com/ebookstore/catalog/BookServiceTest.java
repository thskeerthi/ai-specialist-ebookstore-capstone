package com.ebookstore.catalog;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.BookService;
import com.ebookstore.catalog.book.dto.BookRequest;
import com.ebookstore.catalog.book.dto.BookResponse;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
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
 * Unit tests for {@link BookService}.
 * Uses Mockito — no Spring context, no database.
 */
@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock private BookRepository     bookRepository;
    @Mock private AuthorRepository   authorRepository;
    @Mock private CategoryRepository categoryRepository;

    @InjectMocks
    private BookService bookService;

    private Author   author;
    private Category category;
    private Book     book;

    @BeforeEach
    void setUp() {
        author   = buildAuthor("Robert C. Martin");
        category = buildCategory("Technology");
        book     = buildBook("Clean Code", author, category, new BigDecimal("29.99"));
    }

    // ── listBooks ─────────────────────────────────────────────────────────────

    @Test
    void listBooks_returnsPagedSummaries() {
        Page<Book> page = new PageImpl<>(List.of(book));
        when(bookRepository.findAllActive(any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        PagedResponse<BookSummaryResponse> result =
                bookService.listBooks(null, null, null, null, null, null, PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void listBooks_emptyResult_returnsEmptyPage() {
        when(bookRepository.findAllActive(any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        PagedResponse<BookSummaryResponse> result =
                bookService.listBooks(null, null, null, null, null, null, PageRequest.of(0, 20));

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);
    }

    // ── getBook ───────────────────────────────────────────────────────────────

    @Test
    void getBook_existsAndActive_returnsBookResponse() {
        when(bookRepository.findByIdAndActiveTrue(book.getId())).thenReturn(Optional.of(book));

        BookResponse response = bookService.getBook(book.getId());

        assertThat(response.getTitle()).isEqualTo("Clean Code");
        assertThat(response.getIsbn()).isEqualTo(book.getIsbn());
        assertThat(response.getAuthor().getName()).isEqualTo("Robert C. Martin");
        assertThat(response.getCategory().getName()).isEqualTo("Technology");
    }

    @Test
    void getBook_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(bookRepository.findByIdAndActiveTrue(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBook(unknownId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Book");
    }

    // ── search ────────────────────────────────────────────────────────────────

    @Test
    void search_returnsMatchingBooks() {
        Page<Book> page = new PageImpl<>(List.of(book));
        when(bookRepository.search(eq("clean"), any(Pageable.class))).thenReturn(page);

        PagedResponse<BookSummaryResponse> result =
                bookService.search("clean", PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("Clean Code");
    }

    @Test
    void search_blankQuery_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> bookService.search("  ", PageRequest.of(0, 20)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void search_nullQuery_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> bookService.search(null, PageRequest.of(0, 20)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── listByCategory ────────────────────────────────────────────────────────

    @Test
    void listByCategory_categoryExists_returnsBooks() {
        UUID categoryId = category.getId();
        when(categoryRepository.existsById(categoryId)).thenReturn(true);
        when(bookRepository.findByCategoryIdAndActiveTrue(eq(categoryId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book)));

        PagedResponse<BookSummaryResponse> result =
                bookService.listByCategory(categoryId, PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void listByCategory_categoryNotFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(categoryRepository.existsById(unknownId)).thenReturn(false);

        assertThatThrownBy(() -> bookService.listByCategory(unknownId, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    // ── listByAuthor ──────────────────────────────────────────────────────────

    @Test
    void listByAuthor_authorExists_returnsBooks() {
        UUID authorId = author.getId();
        when(authorRepository.existsById(authorId)).thenReturn(true);
        when(bookRepository.findByAuthorIdAndActiveTrue(eq(authorId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book)));

        PagedResponse<BookSummaryResponse> result =
                bookService.listByAuthor(authorId, PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void listByAuthor_authorNotFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(authorRepository.existsById(unknownId)).thenReturn(false);

        assertThatThrownBy(() -> bookService.listByAuthor(unknownId, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Author");
    }

    // ── createBook ────────────────────────────────────────────────────────────

    @Test
    void createBook_success_returnsBookResponse() {
        BookRequest request = buildRequest("New Book", "9780000000001",
                author.getId(), category.getId(), new BigDecimal("19.99"));

        when(bookRepository.findByIsbn("9780000000001")).thenReturn(Optional.empty());
        when(authorRepository.findById(author.getId())).thenReturn(Optional.of(author));
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> {
            Book b = inv.getArgument(0);
            ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
            return b;
        });

        BookResponse response = bookService.createBook(request);

        assertThat(response.getTitle()).isEqualTo("New Book");
        assertThat(response.getIsbn()).isEqualTo("9780000000001");
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void createBook_duplicateIsbn_throwsBusinessRuleException() {
        BookRequest request = buildRequest("Duplicate", book.getIsbn(),
                author.getId(), category.getId(), new BigDecimal("9.99"));
        when(bookRepository.findByIsbn(book.getIsbn())).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ISBN");
    }

    @Test
    void createBook_authorNotFound_throwsResourceNotFoundException() {
        UUID unknownAuthorId = UUID.randomUUID();
        BookRequest request  = buildRequest("Book", "9780000000002",
                unknownAuthorId, category.getId(), new BigDecimal("9.99"));
        when(bookRepository.findByIsbn("9780000000002")).thenReturn(Optional.empty());
        when(authorRepository.findById(unknownAuthorId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Author");
    }

    @Test
    void createBook_categoryNotFound_throwsResourceNotFoundException() {
        UUID unknownCatId = UUID.randomUUID();
        BookRequest request = buildRequest("Book", "9780000000003",
                author.getId(), unknownCatId, new BigDecimal("9.99"));
        when(bookRepository.findByIsbn("9780000000003")).thenReturn(Optional.empty());
        when(authorRepository.findById(author.getId())).thenReturn(Optional.of(author));
        when(categoryRepository.findById(unknownCatId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    // ── updateBook ────────────────────────────────────────────────────────────

    @Test
    void updateBook_success_updatesFields() {
        BookRequest request = buildRequest("Updated Title", book.getIsbn(),
                author.getId(), category.getId(), new BigDecimal("39.99"));
        when(bookRepository.findById(book.getId())).thenReturn(Optional.of(book));
        when(bookRepository.findByIsbn(book.getIsbn())).thenReturn(Optional.of(book));
        when(authorRepository.findById(author.getId())).thenReturn(Optional.of(author));
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        BookResponse response = bookService.updateBook(book.getId(), request);

        assertThat(response.getTitle()).isEqualTo("Updated Title");
        assertThat(response.getPrice()).isEqualByComparingTo("39.99");
    }

    @Test
    void updateBook_notFound_throwsResourceNotFoundException() {
        UUID unknownId  = UUID.randomUUID();
        BookRequest req = buildRequest("T", "9780000000099",
                author.getId(), category.getId(), new BigDecimal("1.00"));
        when(bookRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.updateBook(unknownId, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateBook_isbnConflict_throwsBusinessRuleException() {
        Book otherBook = buildBook("Other Book", author, category, new BigDecimal("5.00"));
        // otherBook has a different isbn
        BookRequest request = buildRequest("Updated", otherBook.getIsbn(),
                author.getId(), category.getId(), new BigDecimal("5.00"));
        when(bookRepository.findById(book.getId())).thenReturn(Optional.of(book));
        when(bookRepository.findByIsbn(otherBook.getIsbn())).thenReturn(Optional.of(otherBook));

        assertThatThrownBy(() -> bookService.updateBook(book.getId(), request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ISBN");
    }

    // ── deleteBook ────────────────────────────────────────────────────────────

    @Test
    void deleteBook_setsActiveFalse() {
        when(bookRepository.findById(book.getId())).thenReturn(Optional.of(book));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        bookService.deleteBook(book.getId());

        assertThat(book.isActive()).isFalse();
        verify(bookRepository).save(book);
    }

    @Test
    void deleteBook_notFound_throwsResourceNotFoundException() {
        UUID unknownId = UUID.randomUUID();
        when(bookRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.deleteBook(unknownId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Author buildAuthor(String name) {
        Author a = new Author();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setName(name);
        return a;
    }

    private Category buildCategory(String name) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
        c.setName(name);
        return c;
    }

    private Book buildBook(String title, Author author, Category category, BigDecimal price) {
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle(title);
        b.setIsbn("978" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        b.setPrice(price);
        b.setAuthor(author);
        b.setCategory(category);
        b.setLanguage("English");
        return b;
    }

    private BookRequest buildRequest(String title, String isbn,
                                     UUID authorId, UUID categoryId, BigDecimal price) {
        BookRequest r = new BookRequest();
        r.setTitle(title);
        r.setIsbn(isbn);
        r.setPrice(price);
        r.setAuthorId(authorId);
        r.setCategoryId(categoryId);
        return r;
    }
}
