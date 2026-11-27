package com.ebookstore.giftpoints;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link GiftPointTransaction}.
 */
public interface GiftPointTransactionRepository extends JpaRepository<GiftPointTransaction, UUID> {

    Page<GiftPointTransaction> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    List<GiftPointTransaction> findByOrderId(UUID orderId);
}
