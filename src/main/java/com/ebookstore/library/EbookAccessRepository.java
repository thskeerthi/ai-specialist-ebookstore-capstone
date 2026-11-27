package com.ebookstore.library;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link EbookAccess}.
 */
public interface EbookAccessRepository extends JpaRepository<EbookAccess, UUID> {

    Page<EbookAccess> findByUserId(UUID userId, Pageable pageable);

    Optional<EbookAccess> findByUserIdAndBookId(UUID userId, UUID bookId);

    List<EbookAccess> findByOrderId(UUID orderId);
}
