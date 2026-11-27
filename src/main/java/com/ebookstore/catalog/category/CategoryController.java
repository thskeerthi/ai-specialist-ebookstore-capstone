package com.ebookstore.catalog.category;

import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.catalog.category.dto.CategoryResponse;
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
 * Public read endpoints for categories.
 *
 * <ul>
 *   <li>GET /api/categories          — list all categories</li>
 *   <li>GET /api/categories/{id}/books — paginated books in a category</li>
 * </ul>
 *
 * <p>All endpoints are public (no token required) per design §5.4.
 * Admin write operations live in {@code AdminController}.
 */
@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Category catalog — public read endpoints")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // ── GET /api/categories ───────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "List all categories")
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        return ResponseEntity.ok(categoryService.listAllCategories());
    }

    // ── GET /api/categories/{id}/books ────────────────────────────────────────

    @GetMapping("/{id}/books")
    @Operation(summary = "Paginated books within a category")
    public ResponseEntity<PagedResponse<BookSummaryResponse>> getCategoryBooks(
            @Parameter(description = "Category UUID") @PathVariable UUID id,

            @Parameter(description = "Page index (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(categoryService.getCategoryBooks(id, pageable));
    }
}
