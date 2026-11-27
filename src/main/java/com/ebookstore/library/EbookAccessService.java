package com.ebookstore.library;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.library.dto.DownloadResponse;
import com.ebookstore.library.dto.LibraryItemResponse;
import com.ebookstore.user.User;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Business logic for ebook access grants, library listing, and download gating.
 *
 * <p>Access is granted by {@code OrderService} immediately after payment.
 * Access is revoked by {@code CancellationService} on order cancellation.
 */
@Service
@Transactional
public class EbookAccessService {

    private final EbookAccessRepository accessRepository;

    public EbookAccessService(EbookAccessRepository accessRepository) {
        this.accessRepository = accessRepository;
    }

    // ── Library listing ───────────────────────────────────────────────────────

    /**
     * Returns the authenticated user's ebook library (all grants, including revoked).
     */
    @Transactional(readOnly = true)
    public PagedResponse<LibraryItemResponse> getLibrary(Pageable pageable) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return new PagedResponse<>(
                accessRepository.findByUserId(userId, pageable)
                        .map(LibraryItemResponse::new));
    }

    // ── Download ──────────────────────────────────────────────────────────────

    /**
     * Processes a download request for the given book.
     *
     * <p>Four checks (design §6.6):
     * <ol>
     *   <li>Access record exists for (userId, bookId)</li>
     *   <li>revoked = false</li>
     *   <li>downloadCount &lt; maxDownloads</li>
     *   <li>accessExpiresAt is null or in the future</li>
     * </ol>
     * On pass: increment downloadCount and return download URL.
     *
     * @throws ResourceNotFoundException if no access record exists
     * @throws BusinessRuleException if the access is revoked, exhausted, or expired
     */
    public DownloadResponse download(UUID bookId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        EbookAccess access = accessRepository.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No ebook access found for book " + bookId));

        if (access.isRevoked()) {
            throw new BusinessRuleException("Ebook access has been revoked");
        }
        if (access.getDownloadCount() >= access.getMaxDownloads()) {
            throw new BusinessRuleException(
                    "Download limit reached (" + access.getMaxDownloads() + " downloads)");
        }
        if (access.getAccessExpiresAt() != null && Instant.now().isAfter(access.getAccessExpiresAt())) {
            throw new BusinessRuleException("Ebook access has expired");
        }

        access.setDownloadCount(access.getDownloadCount() + 1);
        accessRepository.save(access);

        int remaining = access.getMaxDownloads() - access.getDownloadCount();
        return new DownloadResponse(access.getDownloadUrl(), remaining);
    }

    // ── Grant / Revoke (called by OrderService / CancellationService) ─────────

    /**
     * Grants ebook access for a single book on the given order.
     * Called within the order-placement transaction.
     */
    public void grantAccess(User user, Book book, UUID orderId) {
        EbookAccess access = new EbookAccess();
        access.setUser(user);
        access.setBook(book);
        access.setOrderId(orderId);
        access.setDownloadUrl(book.getDownloadFileUrl() != null
                ? book.getDownloadFileUrl()
                : "/downloads/" + book.getId());
        accessRepository.save(access);
    }

    /**
     * Revokes all ebook access records for the given order.
     * Called within the cancellation transaction.
     */
    public void revokeAccessForOrder(UUID orderId) {
        List<EbookAccess> records = accessRepository.findByOrderId(orderId);
        Instant now = Instant.now();
        records.forEach(a -> {
            a.setRevoked(true);
            a.setRevokedAt(now);
        });
        accessRepository.saveAll(records);
    }
}
