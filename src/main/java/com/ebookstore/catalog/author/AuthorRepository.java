package com.ebookstore.catalog.author;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Author}.
 */
public interface AuthorRepository extends JpaRepository<Author, UUID> {

    /**
     * Case-insensitive name search — used by admin duplicate-check and search.
     */
    List<Author> findByNameContainingIgnoreCase(String name);
}
