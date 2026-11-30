package com.ebookstore.config;

import com.ebookstore.auth.RefreshTokenRepository;
import com.ebookstore.order.Order;
import com.ebookstore.order.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Scheduler configuration.
 *
 * <p>Tasks:
 * <ul>
 *   <li>Hourly: log PENDING orders past their 48-hour cancellation window (§6.3).</li>
 *   <li>Daily: delete expired and revoked refresh tokens (design §5.1 — F-12 fix).</li>
 * </ul>
 */
@Configuration
@EnableScheduling
public class SchedulerConfig {

    private static final Logger log = LoggerFactory.getLogger(SchedulerConfig.class);

    private final OrderRepository        orderRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public SchedulerConfig(OrderRepository orderRepository,
                           RefreshTokenRepository refreshTokenRepository) {
        this.orderRepository        = orderRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    /**
     * Runs every hour. Finds PENDING orders whose cancellation deadline has
     * passed and logs them. Admin staff can review and act manually.
     */
    @Scheduled(fixedRate = 3_600_000) // every 60 minutes
    public void reportOverdueCancellationWindows() {
        List<Order> overdue = orderRepository.findOverduePendingOrders(Instant.now());
        if (overdue.isEmpty()) {
            log.debug("Cancellation-window scheduler: no overdue PENDING orders");
            return;
        }
        log.info("Cancellation-window scheduler: {} PENDING order(s) past their 48h window",
                overdue.size());
        overdue.forEach(o ->
                log.info("  → Order {} | user {} | deadline {} | amount {}",
                        o.getId(), o.getUser().getId(),
                        o.getCancellationDeadline(), o.getTotalAmount()));
    }
    /**
     * Runs daily at 02:00 UTC. Deletes refresh tokens that have passed their
     * expiry time, keeping the table small and removing stale data (design §5.1).
     * F-12 fix: adds the missing scheduled cleanup that the design specifies.
     */
    @Scheduled(cron = "0 0 2 * * *") // 02:00 UTC every day
    @Transactional
    public void purgeExpiredRefreshTokens() {
        int deleted = refreshTokenRepository.deleteExpiredBefore(Instant.now());
        if (deleted > 0) {
            log.info("Refresh-token cleanup: deleted {} expired token(s)", deleted);
        } else {
            log.debug("Refresh-token cleanup: no expired tokens found");
        }
    }
}
