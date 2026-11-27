package com.ebookstore.catalog.author;

import com.ebookstore.catalog.author.dto.AuthorResponse;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.common.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Public read endpoints for authors.
 *
 * <ul>
 *   <li>GET /api/authors         — list all authors</li>
 *   <li>GET /api/authors/{id}    — author detail + their books</li>
 * </ul>
 *
 * <p>All endpoints are public (no token required) per design §5.4.
 * Admin write operations live in {@code AdminController}.
 */
@RestController
@RequestMapping("/api/authors")
@Tag(name = "Authors", description = "Author catalog — public read endpoints")
public class AuthorController {

    private final AuthorService authorService;

    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    // ── GET /api/authors ──────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "List all authors")
    public ResponseEntity<List<AuthorResponse>> listAuthors() {
        return ResponseEntity.ok(authorService.listAllAuthors());
    }

    // ── GET /api/authors/{id} ─────────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Get author detail with their active books")
    public ResponseEntity<AuthorWithBooksResponse> getAuthor(
            @Parameter(description = "Author UUID") @PathVariable UUID id,

            @Parameter(description = "Page index for books (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Books page size")
            @RequestParam(defaultValue = "20") int size) {

        AuthorResponse author = authorService.getAuthor(id);
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        PagedResponse<BookSummaryResponse> books = authorService.getAuthorBooks(id, pageable);
        return ResponseEntity.ok(new AuthorWithBooksResponse(author, books));
    }

    // ── Nested response type ──────────────────────────────────────────────────

    /** Combined response with author info and their paginated books. */
    public record AuthorWithBooksResponse(
            AuthorResponse author,
            PagedResponse<BookSummaryResponse> books) {}
}
