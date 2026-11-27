package com.ebookstore.library;

import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.library.dto.DownloadResponse;
import com.ebookstore.library.dto.LibraryItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * My Library endpoints — require CUSTOMER Bearer token.
 *
 * <ul>
 *   <li>GET /api/my-library                    — list purchased ebooks</li>
 *   <li>GET /api/my-library/{bookId}/download  — initiate download</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/my-library")
@Tag(name = "My Library", description = "Ebook library and download management")
public class LibraryController {

    private final EbookAccessService ebookAccessService;

    public LibraryController(EbookAccessService ebookAccessService) {
        this.ebookAccessService = ebookAccessService;
    }

    @GetMapping
    @Operation(summary = "List all purchased ebooks with access details")
    public ResponseEntity<PagedResponse<LibraryItemResponse>> getLibrary(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                ebookAccessService.getLibrary(PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/{bookId}/download")
    @Operation(summary = "Download an ebook (checks access, increments download count)")
    public ResponseEntity<DownloadResponse> download(
            @Parameter(description = "Book UUID") @PathVariable UUID bookId) {
        return ResponseEntity.ok(ebookAccessService.download(bookId));
    }
}
