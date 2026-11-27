package com.ebookstore.library;

import com.ebookstore.catalog.author.Author;
import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.category.Category;
import com.ebookstore.common.exception.BusinessRuleException;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.common.util.SecurityUtils;
import com.ebookstore.library.dto.DownloadResponse;
import com.ebookstore.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EbookAccessService}.
 */
@ExtendWith(MockitoExtension.class)
class EbookAccessServiceTest {

    @Mock private EbookAccessRepository accessRepository;

    @InjectMocks
    private EbookAccessService ebookAccessService;

    private UUID       userId;
    private User       user;
    private Book       book;
    private EbookAccess access;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user   = buildUser(userId);
        book   = buildBook();
        access = buildAccess(user, book, 2, 5, false, null);
    }

    // ── download ──────────────────────────────────────────────────────────────

    @Test
    void download_success_incrementsCountAndReturnsUrl() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(accessRepository.findByUserIdAndBookId(userId, book.getId()))
                    .thenReturn(Optional.of(access));
            when(accessRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            DownloadResponse response = ebookAccessService.download(book.getId());

            assertThat(response.getDownloadUrl()).isNotBlank();
            assertThat(response.getRemainingDownloads()).isEqualTo(2);
            assertThat(access.getDownloadCount()).isEqualTo(3);
        }
    }

    @Test
    void download_revoked_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            access.setRevoked(true);
            when(accessRepository.findByUserIdAndBookId(userId, book.getId()))
                    .thenReturn(Optional.of(access));

            assertThatThrownBy(() -> ebookAccessService.download(book.getId()))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("revoked");
        }
    }

    @Test
    void download_limitReached_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            access = buildAccess(user, book, 5, 5, false, null); // count = max
            when(accessRepository.findByUserIdAndBookId(userId, book.getId()))
                    .thenReturn(Optional.of(access));

            assertThatThrownBy(() -> ebookAccessService.download(book.getId()))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("limit");
        }
    }

    @Test
    void download_expired_throwsBusinessRuleException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            access = buildAccess(user, book, 0, 5, false, Instant.now().minusSeconds(60));
            when(accessRepository.findByUserIdAndBookId(userId, book.getId()))
                    .thenReturn(Optional.of(access));

            assertThatThrownBy(() -> ebookAccessService.download(book.getId()))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("expired");
        }
    }

    @Test
    void download_notFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> su = mockStatic(SecurityUtils.class)) {
            su.when(SecurityUtils::getCurrentUserId).thenReturn(userId);
            when(accessRepository.findByUserIdAndBookId(userId, book.getId()))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> ebookAccessService.download(book.getId()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── grantAccess ───────────────────────────────────────────────────────────

    @Test
    void grantAccess_savesNewAccessRecord() {
        when(accessRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ebookAccessService.grantAccess(user, book, UUID.randomUUID());

        verify(accessRepository).save(any(EbookAccess.class));
    }

    // ── revokeAccessForOrder ──────────────────────────────────────────────────

    @Test
    void revokeAccessForOrder_revokesAllRecords() {
        UUID orderId = UUID.randomUUID();
        when(accessRepository.findByOrderId(orderId)).thenReturn(List.of(access));
        when(accessRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        ebookAccessService.revokeAccessForOrder(orderId);

        assertThat(access.isRevoked()).isTrue();
        assertThat(access.getRevokedAt()).isNotNull();
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private User buildUser(UUID id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setRole(User.Role.CUSTOMER);
        return u;
    }

    private Book buildBook() {
        Author author = new Author();
        ReflectionTestUtils.setField(author, "id", UUID.randomUUID());
        author.setName("Author");
        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id", UUID.randomUUID());
        cat.setName("Cat");
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
        b.setTitle("Test Book");
        b.setIsbn("9780000000001");
        b.setPrice(new BigDecimal("10.00"));
        b.setAuthor(author);
        b.setCategory(cat);
        b.setDownloadFileUrl("https://example.com/book.epub");
        return b;
    }

    private EbookAccess buildAccess(User user, Book book, int downloadCount, int maxDownloads,
                                    boolean revoked, Instant expiresAt) {
        EbookAccess a = new EbookAccess();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setUser(user);
        a.setBook(book);
        a.setOrderId(UUID.randomUUID());
        a.setDownloadUrl("https://example.com/book.epub");
        a.setDownloadCount(downloadCount);
        a.setMaxDownloads(maxDownloads);
        a.setRevoked(revoked);
        a.setAccessExpiresAt(expiresAt);
        return a;
    }
}
