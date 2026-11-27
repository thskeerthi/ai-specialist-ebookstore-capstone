package com.ebookstore.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Inventory}.
 */
public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    Optional<Inventory> findByBookId(UUID bookId);
}
