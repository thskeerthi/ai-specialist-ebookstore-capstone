package com.ebookstore.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Review}.
 */
public interface ReviewRepository extends JpaRepository<Review, UUID> {

    Page<Review> findByBookIdOrderByCreatedAtDesc(UUID bookId, Pageable pageable);

    Optional<Review> findByUserIdAndBookId(UUID userId, UUID bookId);

    boolean existsByUserIdAndBookId(UUID userId, UUID bookId);

    /** Average rating for the given book; returns 0.0 when no reviews exist. */
    @Query("SELECT COALESCE(AVG(CAST(r.rating AS double)), 0.0) FROM Review r WHERE r.book.id = :bookId")
    double computeAverageRating(@Param("bookId") UUID bookId);

    /** Total review count for the given book. */
    @Query("SELECT COUNT(r) FROM Review r WHERE r.book.id = :bookId")
    int countByBookId(@Param("bookId") UUID bookId);
}
