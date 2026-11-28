package com.ebookstore.recommendation;

import com.ebookstore.catalog.book.Book;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.common.exception.ResourceNotFoundException;
import com.ebookstore.order.Order;
import com.ebookstore.order.OrderRepository;
import com.ebookstore.recommendation.dto.RecommendationRequest;
import com.ebookstore.recommendation.dto.RecommendationResponse;
import com.ebookstore.user.User;
import com.ebookstore.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Rule-based recommendation engine — no external AI dependency required.
 *
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Load the user's N most recent orders to extract preference signals:
 *       purchased book IDs, preferred categories (by purchase frequency),
 *       and preferred authors.</li>
 *   <li>Fill the result list (up to {@code limit}) by querying:
 *       <ol type="a">
 *         <li>Active books from the user's most-purchased categories,
 *             excluding already-purchased titles.</li>
 *         <li>Active books from the user's most-purchased authors,
 *             excluding already-purchased titles and already-added IDs.</li>
 *       </ol>
 *   </li>
 *   <li>If the result list is still below {@code limit} (or the user has no
 *       order history), pad with the highest-rated active books that are not
 *       already in the result.</li>
 *   <li>Log the recommendation to {@code ai_recommendation_logs}.</li>
 * </ol>
 *
 * <p>The strategy label exposed to callers is:
 * <ul>
 *   <li>{@code PERSONALISED} — at least one result came from order history signals.</li>
 *   <li>{@code POPULAR} — the user has no order history; purely top-rated fallback.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class RecommendationService {

    /** Name label written to the log and returned to callers. */
    private static final String MODEL_NAME = "rule-based-v1";

    private final OrderRepository           orderRepository;
    private final BookRepository            bookRepository;
    private final UserRepository            userRepository;
    private final RecommendationLogRepository logRepository;

    public RecommendationService(OrderRepository orderRepository,
                                 BookRepository bookRepository,
                                 UserRepository userRepository,
                                 RecommendationLogRepository logRepository) {
        this.orderRepository = orderRepository;
        this.bookRepository  = bookRepository;
        this.userRepository  = userRepository;
        this.logRepository   = logRepository;
    }

    // ── Personalised recommendations ──────────────────────────────────────────

    /**
     * Returns personalised book recommendations for the authenticated user.
     *
     * @param userId  the ID of the requesting user
     * @param request optional hints / limit override
     * @return recommendation response with strategy label and reason
     * @throws ResourceNotFoundException if the user does not exist
     */
    @Transactional
    public RecommendationResponse recommend(UUID userId, RecommendationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        int limit = resolveLimit(request);

        // ── 1. Load purchase history ──────────────────────────────────────────
        List<UUID> purchasedIds = orderRepository.findPurchasedBookIdsByUserId(userId);

        if (purchasedIds.isEmpty()) {
            return popularFallback(user, limit, Collections.emptySet());
        }

        // ── 2. Build preference signals ───────────────────────────────────────
        List<Order> recentOrders = orderRepository.findRecentOrdersWithItems(userId);

        Map<UUID, Long> categoryFreq = new LinkedHashMap<>();
        Map<UUID, Long> authorFreq   = new LinkedHashMap<>();

        for (Order order : recentOrders) {
            for (var item : order.getItems()) {
                Book b = item.getBook();
                categoryFreq.merge(b.getCategory().getId(), 1L, Long::sum);
                authorFreq.merge(b.getAuthor().getId(),   1L, Long::sum);
            }
        }

        // Sort by descending frequency
        List<UUID> topCategories = sortedByFreqDesc(categoryFreq);
        List<UUID> topAuthors    = sortedByFreqDesc(authorFreq);

        Set<UUID> excludedIds = new HashSet<>(purchasedIds);
        List<Book> results    = new ArrayList<>();

        // ── 3a. Same-category books ───────────────────────────────────────────
        for (UUID catId : topCategories) {
            if (results.size() >= limit) break;
            int needed = limit - results.size();
            List<Book> catBooks = bookRepository.findByCategoryExcluding(
                    catId,
                    toNonEmptyExclusion(excludedIds),
                    PageRequest.of(0, needed));
            for (Book b : catBooks) {
                if (results.size() >= limit) break;
                if (excludedIds.add(b.getId())) {
                    results.add(b);
                }
            }
        }

        // ── 3b. Same-author books ─────────────────────────────────────────────
        for (UUID authId : topAuthors) {
            if (results.size() >= limit) break;
            int needed = limit - results.size();
            List<Book> authBooks = bookRepository.findByAuthorExcluding(
                    authId,
                    toNonEmptyExclusion(excludedIds),
                    PageRequest.of(0, needed));
            for (Book b : authBooks) {
                if (results.size() >= limit) break;
                if (excludedIds.add(b.getId())) {
                    results.add(b);
                }
            }
        }

        // ── 3c. Pad with popular fallback if still short ──────────────────────
        if (results.size() < limit) {
            int needed = limit - results.size();
            List<Book> popular = bookRepository.findTopRatedExcluding(
                    toNonEmptyExclusion(excludedIds),
                    PageRequest.of(0, needed));
            for (Book b : popular) {
                if (results.size() >= limit) break;
                if (excludedIds.add(b.getId())) {
                    results.add(b);
                }
            }
        }

        String strategy = "PERSONALISED";
        String reason   = buildPersonalisedReason(topCategories, topAuthors, purchasedIds.size());

        logRecommendation(user, hint(request), results, strategy);

        return new RecommendationResponse(
                results.stream().map(BookSummaryResponse::new).collect(Collectors.toList()),
                strategy,
                reason);
    }

    // ── Similar books (public) ─────────────────────────────────────────────────

    /**
     * Returns active books similar to the given book (same category, then same author).
     * This endpoint is public — no user context required.
     *
     * @param bookId the seed book's ID
     * @param limit  number of results (1–50)
     * @throws ResourceNotFoundException if the seed book is not found or inactive
     */
    @Transactional
    public RecommendationResponse similarBooks(UUID bookId, int limit) {
        Book seed = bookRepository.findByIdAndActiveTrue(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book", "id", bookId));

        Set<UUID> excluded = new HashSet<>(Set.of(seed.getId()));
        List<Book> results = new ArrayList<>();

        // Same-category books first
        List<Book> catBooks = bookRepository.findByCategoryExcluding(
                seed.getCategory().getId(),
                toNonEmptyExclusion(excluded),
                PageRequest.of(0, limit));
        for (Book b : catBooks) {
            if (results.size() >= limit) break;
            if (excluded.add(b.getId())) results.add(b);
        }

        // Same-author books next
        if (results.size() < limit) {
            List<Book> authBooks = bookRepository.findByAuthorExcluding(
                    seed.getAuthor().getId(),
                    toNonEmptyExclusion(excluded),
                    PageRequest.of(0, limit - results.size()));
            for (Book b : authBooks) {
                if (results.size() >= limit) break;
                if (excluded.add(b.getId())) results.add(b);
            }
        }

        // Pad with popular
        if (results.size() < limit) {
            List<Book> popular = bookRepository.findTopRatedExcluding(
                    toNonEmptyExclusion(excluded),
                    PageRequest.of(0, limit - results.size()));
            for (Book b : popular) {
                if (results.size() >= limit) break;
                if (excluded.add(b.getId())) results.add(b);
            }
        }

        String reason = String.format(
                "Books similar to \"%s\" (category: %s, author: %s)",
                seed.getTitle(), seed.getCategory().getName(), seed.getAuthor().getName());

        logRecommendation(null, "similar:" + bookId, results, "SIMILAR_BOOKS");

        return new RecommendationResponse(
                results.stream().map(BookSummaryResponse::new).collect(Collectors.toList()),
                "SIMILAR_BOOKS",
                reason);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RecommendationResponse popularFallback(User user, int limit, Set<UUID> excluded) {
        List<Book> popular = bookRepository.findTopRatedExcluding(
                toNonEmptyExclusion(excluded),
                PageRequest.of(0, limit));

        logRecommendation(user, "fallback:popular", popular, "POPULAR");

        return new RecommendationResponse(
                popular.stream().map(BookSummaryResponse::new).collect(Collectors.toList()),
                "POPULAR",
                "Top-rated books — start your reading journey!");
    }

    private static int resolveLimit(RecommendationRequest request) {
        if (request == null || request.getLimit() == null) return 10;
        return Math.min(Math.max(request.getLimit(), 1), 50);
    }

    private static String hint(RecommendationRequest request) {
        return (request != null && request.getHint() != null) ? request.getHint() : null;
    }

    private static List<UUID> sortedByFreqDesc(Map<UUID, Long> freq) {
        return freq.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private static String buildPersonalisedReason(List<UUID> topCategories,
                                                   List<UUID> topAuthors,
                                                   int purchaseCount) {
        return String.format(
                "Personalised based on %d purchased book(s) across %d category(ies) and %d author(s).",
                purchaseCount, topCategories.size(), topAuthors.size());
    }

    /**
     * JPQL {@code NOT IN} with an empty collection causes a parse error in some JPA
     * providers. We guard against it by supplying a sentinel UUID that will never
     * match a real book.
     */
    private static Collection<UUID> toNonEmptyExclusion(Set<UUID> excluded) {
        if (excluded.isEmpty()) {
            return Set.of(new UUID(0, 0));
        }
        return excluded;
    }

    private void logRecommendation(User user, String queryText,
                                   List<Book> books, String strategy) {
        RecommendationLog log = new RecommendationLog();
        log.setUser(user);
        log.setQueryText(queryText);
        log.setModelUsed(MODEL_NAME + ":" + strategy);
        log.setRecommendedBookIds(
                books.stream()
                     .map(b -> b.getId().toString())
                     .collect(Collectors.joining(",")));
        logRepository.save(log);
    }
}
