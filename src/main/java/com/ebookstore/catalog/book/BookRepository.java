package com.ebookstore.catalog.book;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Book}.
 */
public interface BookRepository extends JpaRepository<Book, UUID> {

    /** Find active book by ID — used for public detail endpoint. */
    Optional<Book> findByIdAndActiveTrue(UUID id);

    /** Find book by ISBN — used by admin duplicate-check. */
    Optional<Book> findByIsbn(String isbn);

    /**
     * Paginated list of active books with optional filters.
     * All filter parameters are nullable — null means "no filter".
     */
    @Query("""
        SELECT b FROM Book b
        WHERE b.active = true
          AND (:categoryId IS NULL OR b.category.id = :categoryId)
          AND (:authorId   IS NULL OR b.author.id   = :authorId)
          AND (:language   IS NULL OR lower(b.language) = lower(:language))
          AND (:minPrice   IS NULL OR b.price >= :minPrice)
          AND (:maxPrice   IS NULL OR b.price <= :maxPrice)
          AND (:minRating  IS NULL OR b.averageRating >= :minRating)
        """)
    Page<Book> findAllActive(
            @Param("categoryId") UUID categoryId,
            @Param("authorId")   UUID authorId,
            @Param("language")   String language,
            @Param("minPrice")   BigDecimal minPrice,
            @Param("maxPrice")   BigDecimal maxPrice,
            @Param("minRating")  BigDecimal minRating,
            Pageable pageable);

    /**
     * Full-text search across title, description, and author name.
     * Uses JPQL LOWER + LIKE for portability with H2 test database.
     */
    @Query("""
        SELECT b FROM Book b
        WHERE b.active = true
          AND (lower(b.title) LIKE lower(concat('%', :query, '%'))
            OR lower(b.description) LIKE lower(concat('%', :query, '%'))
            OR lower(b.author.name) LIKE lower(concat('%', :query, '%')))
        """)
    Page<Book> search(@Param("query") String query, Pageable pageable);

    /** All active books by category — used by CategoryController. */
    Page<Book> findByCategoryIdAndActiveTrue(UUID categoryId, Pageable pageable);

    /** All active books by author — used by AuthorController. */
    Page<Book> findByAuthorIdAndActiveTrue(UUID authorId, Pageable pageable);

    /**
     * Active books in the same category, excluding a set of already-known book IDs.
     * Used by the recommendation engine to find similar titles.
     */
    @Query("""
        SELECT b FROM Book b
        WHERE b.active = true
          AND b.category.id = :categoryId
          AND b.id NOT IN :excludedIds
        ORDER BY b.averageRating DESC, b.reviewCount DESC
        """)
    List<Book> findByCategoryExcluding(
            @Param("categoryId") UUID categoryId,
            @Param("excludedIds") Collection<UUID> excludedIds,
            Pageable pageable);

    /**
     * Active books by the same author, excluding a set of already-known book IDs.
     * Used by the recommendation engine to surface more titles from liked authors.
     */
    @Query("""
        SELECT b FROM Book b
        WHERE b.active = true
          AND b.author.id = :authorId
          AND b.id NOT IN :excludedIds
        ORDER BY b.averageRating DESC, b.reviewCount DESC
        """)
    List<Book> findByAuthorExcluding(
            @Param("authorId") UUID authorId,
            @Param("excludedIds") Collection<UUID> excludedIds,
            Pageable pageable);

    /**
     * Top-rated active books, excluding a set of already-known book IDs.
     * Used as the fallback strategy when a user has no order history.
     */
    @Query("""
        SELECT b FROM Book b
        WHERE b.active = true
          AND b.id NOT IN :excludedIds
        ORDER BY b.averageRating DESC, b.reviewCount DESC
        """)
    List<Book> findTopRatedExcluding(
            @Param("excludedIds") Collection<UUID> excludedIds,
            Pageable pageable);
}
