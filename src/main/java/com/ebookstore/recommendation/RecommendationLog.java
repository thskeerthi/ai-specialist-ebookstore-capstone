package com.ebookstore.recommendation;

import com.ebookstore.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code ai_recommendation_logs} table (V15 migration).
 *
 * <p>Records each recommendation request so it can be audited and analysed.
 * {@code recommendedBookIds} is stored as a simple comma-separated TEXT column
 * for H2 test-compatibility (the PostgreSQL schema uses UUID[]).
 */
@Entity
@Table(name = "ai_recommendation_logs")
public class RecommendationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "query_text", columnDefinition = "TEXT")
    private String queryText;

    /**
     * Comma-separated list of recommended book UUIDs.
     * Stored as TEXT for H2 compatibility; the PostgreSQL DDL defines UUID[].
     */
    @Column(name = "recommended_book_ids", columnDefinition = "TEXT")
    private String recommendedBookIds;

    @Column(name = "model_used", length = 100)
    private String modelUsed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public UUID getId()                                   { return id; }
    public User getUser()                                 { return user; }
    public void setUser(User user)                        { this.user = user; }
    public String getQueryText()                          { return queryText; }
    public void setQueryText(String queryText)            { this.queryText = queryText; }
    public String getRecommendedBookIds()                 { return recommendedBookIds; }
    public void setRecommendedBookIds(String ids)         { this.recommendedBookIds = ids; }
    public String getModelUsed()                          { return modelUsed; }
    public void setModelUsed(String modelUsed)            { this.modelUsed = modelUsed; }
    public Instant getCreatedAt()                         { return createdAt; }
}
