package com.ebookstore.catalog.book;

import com.ebookstore.catalog.book.dto.BookResponse;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.common.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Public read endpoints for the book catalog.
 *
 * <ul>
 *   <li>GET /api/books         — paginated list with filters</li>
 *   <li>GET /api/books/{id}    — book detail</li>
 *   <li>GET /api/books/search  — full-text search</li>
 * </ul>
 *
 * <p>All endpoints are public (no token required) per design §5.4.
 * Admin write operations live in {@code AdminController}.
 */
@RestController
@RequestMapping("/api/books")
@Tag(name = "Books", description = "Book catalog — public read endpoints")
public class BookController {

    // F-15 fix: whitelist allowed sort fields to prevent HTTP 500 on unknown fields
    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("title", "price", "averageRating", "publishedDate", "reviewCount");

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    // ── GET /api/books ────────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "Paginated list of active books with optional filters")
    public ResponseEntity<PagedResponse<BookSummaryResponse>> listBooks(
            @Parameter(description = "Filter by category ID")
            @RequestParam(required = false) UUID categoryId,

            @Parameter(description = "Filter by author ID")
            @RequestParam(required = false) UUID authorId,

            @Parameter(description = "Filter by language (case-insensitive)")
            @RequestParam(required = false) String language,

            @Parameter(description = "Minimum price (inclusive)")
            @RequestParam(required = false) BigDecimal minPrice,

            @Parameter(description = "Maximum price (inclusive)")
            @RequestParam(required = false) BigDecimal maxPrice,

            @Parameter(description = "Minimum average rating (inclusive, 1–5)")
            @RequestParam(required = false) BigDecimal minRating,

            @Parameter(description = "Page index (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Sort field (e.g. title, price, averageRating)")
            @RequestParam(defaultValue = "title") String sortBy,

            @Parameter(description = "Sort direction: asc or desc")
            @RequestParam(defaultValue = "asc") String sortDir) {

        // F-15: sanitise sortBy against whitelist; fall back to "title" for unknown values
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "title";
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(safeSortBy).descending()
                : Sort.by(safeSortBy).ascending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);

        return ResponseEntity.ok(
                bookService.listBooks(categoryId, authorId, language,
                        minPrice, maxPrice, minRating, pageable));
    }

    // ── GET /api/books/search ─────────────────────────────────────────────────

    @GetMapping("/search")
    @Operation(summary = "Full-text search by title, author, or description")
    public ResponseEntity<PagedResponse<BookSummaryResponse>> search(
            @Parameter(description = "Search query string", required = true)
            @RequestParam String q,

            @Parameter(description = "Page index (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(bookService.search(q, pageable));
    }

    // ── GET /api/books/{id} ───────────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Get full book detail by ID")
    public ResponseEntity<BookResponse> getBook(
            @Parameter(description = "Book UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(bookService.getBook(id));
    }
}
