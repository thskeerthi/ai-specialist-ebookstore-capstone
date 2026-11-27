package com.ebookstore.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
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
    java.util.List<Order> findOverduePendingOrders(@Param("now") Instant now);
}
