package com.ebookstore.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Order}.
 */
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Page<Order> findByUserIdOrderByOrderedAtDesc(UUID userId, Pageable pageable);

    Optional<Order> findByIdAndUserId(UUID id, UUID userId);

    /** Admin query: all orders, optionally filtered by status. */
    @Query("SELECT o FROM Order o WHERE (:status IS NULL OR o.status = :status) ORDER BY o.orderedAt DESC")
    Page<Order> findAllFiltered(@Param("status") OrderStatus status, Pageable pageable);

    /** Used by the hourly cancellation-window scheduler. */
    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.cancellationDeadline < :now")
    List<Order> findOverduePendingOrders(@Param("now") Instant now);

    /**
     * Returns the distinct book IDs that a user has purchased across all orders.
     * Used by the recommendation engine to build preference signals and
     * exclude already-purchased titles.
     */
    @Query("""
        SELECT DISTINCT oi.book.id
        FROM Order o JOIN o.items oi
        WHERE o.user.id = :userId
        """)
    List<UUID> findPurchasedBookIdsByUserId(@Param("userId") UUID userId);

    /**
     * Returns the 10 most recently purchased orders (with items eagerly fetched)
     * for a given user. The limit is applied in JPQL to avoid Hibernate's
     * in-memory pagination warning (HHH90003004) that occurs when combining
     * JOIN FETCH with Pageable.
     */
    @Query("""
        SELECT DISTINCT o FROM Order o
        JOIN FETCH o.items oi
        JOIN FETCH oi.book b
        JOIN FETCH b.author
        JOIN FETCH b.category
        WHERE o.user.id = :userId
        ORDER BY o.orderedAt DESC
        LIMIT 10
        """)
    List<Order> findRecentOrdersWithItems(@Param("userId") UUID userId);
}
