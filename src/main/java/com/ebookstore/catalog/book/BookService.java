package com.ebookstore.catalog.book;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.author.AuthorRepository;
import com.ebookstore.catalog.book.dto.BookRequest;
import com.ebookstore.catalog.book.dto.BookResponse;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.catalog.category.CategoryRepository;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Business logic for the book catalog.
 *
 * <p>Covers public read operations (list, detail, search) and admin write
 * operations (create, update, soft-delete). Inventory management is
 * handled separately by {@link com.ebookstore.inventory.InventoryService}.
 */
@Service
@Transactional
public class BookService {

    private final BookRepository     bookRepository;
    private final AuthorRepository   authorRepository;
    private final CategoryRepository categoryRepository;

    public BookService(BookRepository bookRepository,
                       AuthorRepository authorRepository,
                       CategoryRepository categoryRepository) {
        this.bookRepository     = bookRepository;
        this.authorRepository   = authorRepository;
        this.categoryRepository = categoryRepository;
    }

    // ── Public read operations ────────────────────────────────────────────────

    /**
     * Returns a paginated list of active books with optional filters.
     *
     * @param categoryId optional category filter
     * @param authorId   optional author filter
     * @param language   optional language filter (case-insensitive)
     * @param minPrice   optional minimum price
     * @param maxPrice   optional maximum price
     * @param minRating  optional minimum average rating
     * @param pageable   pagination and sort specification
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> listBooks(
            UUID categoryId, UUID authorId, String language,
            BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minRating,
            Pageable pageable) {

        Page<BookSummaryResponse> page = bookRepository
                .findAllActive(categoryId, authorId, language, minPrice, maxPrice, minRating, pageable)
                .map(BookSummaryResponse::new);
        return new PagedResponse<>(page);
    }

    /**
     * Returns full book details for the given ID.
     *
     * @throws ResourceNotFoundException if the book does not exist or is inactive
     */
    @Transactional(readOnly = true)
    public BookResponse getBook(UUID id) {
        Book book = bookRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", id));
        return new BookResponse(book);
    }

    /**
     * Full-text search across title, description, and author name.
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> search(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        Page<BookSummaryResponse> page = bookRepository
                .search(query.strip(), pageable)
                .map(BookSummaryResponse::new);
        return new PagedResponse<>(page);
    }

    /**
     * Returns all active books in the given category (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> listByCategory(UUID categoryId, Pageable pageable) {
        // Validate category exists
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", "id", categoryId);
        }
        Page<BookSummaryResponse> page = bookRepository
                .findByCategoryIdAndActiveTrue(categoryId, pageable)
                .map(BookSummaryResponse::new);
        return new PagedResponse<>(page);
    }

    /**
     * Returns all active books by the given author (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> listByAuthor(UUID authorId, Pageable pageable) {
        // Validate author exists
        if (!authorRepository.existsById(authorId)) {
            throw new ResourceNotFoundException("Author", "id", authorId);
        }
        Page<BookSummaryResponse> page = bookRepository
                .findByAuthorIdAndActiveTrue(authorId, pageable)
                .map(BookSummaryResponse::new);
        return new PagedResponse<>(page);
    }

    // ── Admin write operations ────────────────────────────────────────────────

    /**
     * Creates a new book.
     *
     * @throws BusinessRuleException if the ISBN is already taken
     * @throws ResourceNotFoundException if author or category not found
     */
    public BookResponse createBook(BookRequest request) {
        if (bookRepository.findByIsbn(request.getIsbn()).isPresent()) {
            throw new BusinessRuleException("ISBN already exists: " + request.getIsbn());
        }

        Author author = authorRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new ResourceNotFoundException("Author", "id", request.getAuthorId()));
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        Book book = new Book();
        applyRequest(book, request, author, category);
        return new BookResponse(bookRepository.save(book));
    }

    /**
     * Updates an existing book.
     *
     * @throws ResourceNotFoundException if the book does not exist
     * @throws BusinessRuleException if the new ISBN conflicts with another book
     */
    public BookResponse updateBook(UUID id, BookRequest request) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", id));

        // ISBN uniqueness check: allow same ISBN on the same book
        bookRepository.findByIsbn(request.getIsbn()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessRuleException("ISBN already used by another book: " + request.getIsbn());
            }
        });

        Author author = authorRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new ResourceNotFoundException("Author", "id", request.getAuthorId()));
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        applyRequest(book, request, author, category);
        return new BookResponse(bookRepository.save(book));
    }

    /**
     * Soft-deletes a book by setting {@code active = false}.
     *
     * @throws ResourceNotFoundException if the book does not exist
     */
    public void deleteBook(UUID id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", id));
        book.setActive(false);
        bookRepository.save(book);
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private void applyRequest(Book book, BookRequest request, Author author, Category category) {
        book.setTitle(request.getTitle());
        book.setIsbn(request.getIsbn());
        book.setDescription(request.getDescription());
        book.setPrice(request.getPrice());
        book.setPages(request.getPages());
        book.setLanguage(request.getLanguage() != null ? request.getLanguage() : "English");
        book.setPublishedDate(request.getPublishedDate());
        book.setCoverImageUrl(request.getCoverImageUrl());
        book.setDownloadFileUrl(request.getDownloadFileUrl());
        book.setAuthor(author);
        book.setCategory(category);
    }
}
