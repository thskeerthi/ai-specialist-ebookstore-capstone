package com.ebookstore.recommendation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link RecommendationLog}.
 */
public interface RecommendationLogRepository extends JpaRepository<RecommendationLog, UUID> {
}
