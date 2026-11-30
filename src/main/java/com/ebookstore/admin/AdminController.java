package com.ebookstore.admin;

import com.ebookstore.catalog.author.AuthorService;
import com.ebookstore.catalog.author.dto.AuthorRequest;
import com.ebookstore.catalog.author.dto.AuthorResponse;
import com.ebookstore.catalog.book.BookService;
import com.ebookstore.catalog.book.dto.BookRequest;
import com.ebookstore.catalog.book.dto.BookResponse;
import com.ebookstore.catalog.category.CategoryService;
import com.ebookstore.catalog.category.dto.CategoryRequest;
import com.ebookstore.catalog.category.dto.CategoryResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.giftpoints.GiftPointsService;
import com.ebookstore.inventory.InventoryService;
import com.ebookstore.order.CancellationService;
import com.ebookstore.order.OrderService;
import com.ebookstore.order.OrderStatus;
import com.ebookstore.order.dto.OrderResponse;
import com.ebookstore.order.dto.OrderSummaryResponse;
import com.ebookstore.user.UserService;
import com.ebookstore.user.dto.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * Admin-only management endpoints — all require {@code ROLE_ADMIN} (Bearer token).
 *
 * <ul>
 *   <li>POST   /api/admin/books                        — create book</li>
 *   <li>PUT    /api/admin/books/{id}                   — update book</li>
 *   <li>DELETE /api/admin/books/{id}                   — soft-delete book</li>
 *   <li>PUT    /api/admin/books/{id}/inventory         — set inventory quantity</li>
 *   <li>POST   /api/admin/authors                      — create author</li>
 *   <li>PUT    /api/admin/authors/{id}                 — update author</li>
 *   <li>POST   /api/admin/categories                   — create category</li>
 *   <li>PUT    /api/admin/categories/{id}              — update category</li>
 *   <li>GET    /api/admin/orders                       — list all orders (paged)</li>
 *   <li>GET    /api/admin/orders/{id}                  — order detail</li>
 *   <li>PUT    /api/admin/orders/{id}/status           — advance order status</li>
 *   <li>POST   /api/admin/orders/{id}/cancel           — force-cancel any order</li>
 *   <li>GET    /api/admin/users                        — list all users (paged)</li>
 *   <li>GET    /api/admin/users/{id}                   — user detail</li>
 *   <li>PUT    /api/admin/users/{id}/gift-points       — adjust gift-points balance</li>
 *   <li>PUT    /api/admin/users/{id}/enabled           — enable / disable user</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Admin-only management operations")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final BookService         bookService;
    private final AuthorService       authorService;
    private final CategoryService     categoryService;
    private final InventoryService    inventoryService;
    private final OrderService        orderService;
    private final CancellationService cancellationService;
    private final GiftPointsService   giftPointsService;
    private final UserService         userService;

    public AdminController(BookService bookService,
                           AuthorService authorService,
                           CategoryService categoryService,
                           InventoryService inventoryService,
                           OrderService orderService,
                           CancellationService cancellationService,
                           GiftPointsService giftPointsService,
                           UserService userService) {
        this.bookService          = bookService;
        this.authorService        = authorService;
        this.categoryService      = categoryService;
        this.inventoryService     = inventoryService;
        this.orderService         = orderService;
        this.cancellationService  = cancellationService;
        this.giftPointsService    = giftPointsService;
        this.userService          = userService;
    }

    // ── Book management ───────────────────────────────────────────────────────

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new book")
    public ResponseEntity<BookResponse> createBook(
            @Valid @RequestBody BookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookService.createBook(request));
    }

    @PutMapping("/books/{id}")
    @Operation(summary = "Update an existing book")
    public ResponseEntity<BookResponse> updateBook(
            @Parameter(description = "Book UUID") @PathVariable UUID id,
            @Valid @RequestBody BookRequest request) {
        return ResponseEntity.ok(bookService.updateBook(id, request));
    }

    @DeleteMapping("/books/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Soft-delete a book (sets active = false)")
    public ResponseEntity<Void> deleteBook(
            @Parameter(description = "Book UUID") @PathVariable UUID id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    // ── Inventory management ──────────────────────────────────────────────────

    @PutMapping("/books/{id}/inventory")
    @Operation(summary = "Set inventory quantity for a book")
    public ResponseEntity<Map<String, Object>> setInventory(
            @Parameter(description = "Book UUID") @PathVariable UUID id,
            @Valid @RequestBody SetInventoryRequest request) {
        int newQuantity = inventoryService.setQuantity(id, request.getQuantity());
        return ResponseEntity.ok(Map.of("bookId", id, "quantity", newQuantity));
    }

    // ── Author management ─────────────────────────────────────────────────────

    @PostMapping("/authors")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new author")
    public ResponseEntity<AuthorResponse> createAuthor(
            @Valid @RequestBody AuthorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authorService.createAuthor(request));
    }

    @PutMapping("/authors/{id}")
    @Operation(summary = "Update an existing author")
    public ResponseEntity<AuthorResponse> updateAuthor(
            @Parameter(description = "Author UUID") @PathVariable UUID id,
            @Valid @RequestBody AuthorRequest request) {
        return ResponseEntity.ok(authorService.updateAuthor(id, request));
    }

    // ── Category management ───────────────────────────────────────────────────

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new category")
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Update an existing category")
    public ResponseEntity<CategoryResponse> updateCategory(
            @Parameter(description = "Category UUID") @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(categoryService.updateCategory(id, request));
    }

    // ── Order management ──────────────────────────────────────────────────────

    @GetMapping("/orders")
    @Operation(summary = "List all orders (paginated, optionally filtered by status)")
    public ResponseEntity<PagedResponse<OrderSummaryResponse>> listOrders(
            @Parameter(description = "Filter by status (optional)")
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                orderService.listAllOrders(status, PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Get any order by ID (admin view)")
    public ResponseEntity<OrderResponse> getOrder(
            @Parameter(description = "Order UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrderAdmin(id));
    }

    @PutMapping("/orders/{id}/status")
    @Operation(summary = "Advance order status (PENDING→CONFIRMED→SHIPPED→DELIVERED)")
    public ResponseEntity<OrderResponse> advanceOrderStatus(
            @Parameter(description = "Order UUID") @PathVariable UUID id,
            @Valid @RequestBody AdvanceStatusRequest request) {
        return ResponseEntity.ok(orderService.advanceStatus(id, request.getStatus()));
    }

    @PostMapping("/orders/{id}/cancel")
    @Operation(summary = "Force-cancel any order (admin override — bypasses 48 h window)")
    public ResponseEntity<OrderResponse> cancelOrderAdmin(
            @Parameter(description = "Order UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(cancellationService.cancel(id, null, null, true));
    }

    // ── User management ───────────────────────────────────────────────────────

    @GetMapping("/users")
    @Operation(summary = "List all users (paginated)")
    public ResponseEntity<PagedResponse<UserProfileResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                new PagedResponse<>(userService.getAllUsers(PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user detail by ID")
    public ResponseEntity<UserProfileResponse> getUser(
            @Parameter(description = "User UUID") @PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/users/{userId}/gift-points")
    @Operation(summary = "Manually credit or debit a user's gift-points balance")
    public ResponseEntity<Map<String, Object>> adjustGiftPoints(
            @Parameter(description = "User UUID") @PathVariable UUID userId,
            @Valid @RequestBody GiftPointsAdjustRequest request) {
        giftPointsService.adminAdjust(userId, request.getPoints(), request.getDescription());
        return ResponseEntity.ok(Map.of(
                "userId",      userId,
                "adjustment",  request.getPoints(),
                "description", request.getDescription()));
    }

    @PutMapping("/users/{userId}/enabled")
    @Operation(summary = "Enable or disable a user account")
    public ResponseEntity<Map<String, Object>> setUserEnabled(
            @Parameter(description = "User UUID") @PathVariable UUID userId,
            @Valid @RequestBody SetEnabledRequest request) {
        orderService.setUserEnabled(userId, request.isEnabled());
        return ResponseEntity.ok(Map.of("userId", userId, "enabled", request.isEnabled()));
    }

    // ── Nested request DTOs ───────────────────────────────────────────────────

    /** Request body for PUT /api/admin/books/{id}/inventory */
    public static class SetInventoryRequest {
        @Min(value = 0, message = "Quantity must not be negative")
        private int quantity;
        public int  getQuantity()          { return quantity; }
        public void setQuantity(int q)     { this.quantity = q; }
    }

    /** Request body for PUT /api/admin/orders/{id}/status */
    public static class AdvanceStatusRequest {
        @NotNull(message = "Status is required")
        private OrderStatus status;
        public OrderStatus getStatus()             { return status; }
        public void        setStatus(OrderStatus s){ this.status = s; }
    }

    /** Request body for PUT /api/admin/users/{userId}/gift-points */
    public static class GiftPointsAdjustRequest {
        private int points;
        @NotBlank(message = "Description is required")
        private String description;
        public int    getPoints()              { return points; }
        public void   setPoints(int p)         { this.points = p; }
        public String getDescription()         { return description; }
        public void   setDescription(String d) { this.description = d; }
    }

    /** Request body for PUT /api/admin/users/{userId}/enabled */
    public static class SetEnabledRequest {
        private boolean enabled;
        public boolean isEnabled()         { return enabled; }
        public void    setEnabled(boolean e){ this.enabled = e; }
    }
}
