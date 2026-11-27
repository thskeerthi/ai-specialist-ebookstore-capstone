package com.ebookstore.config;

import com.ebookstore.order.Order;
import com.ebookstore.order.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.util.List;

/**
 * Scheduler configuration.
 *
 * <p>The hourly task logs PENDING orders where the 48-hour cancellation
 * window has passed. It does <strong>not</strong> auto-cancel orders —
 * it only logs/reports so that operations teams are aware (design §6.3).
 * The customer-facing cancellation endpoint enforces the deadline check.
 */
@Configuration
@EnableScheduling
public class SchedulerConfig {

    private static final Logger log = LoggerFactory.getLogger(SchedulerConfig.class);

    private final OrderRepository orderRepository;

    public SchedulerConfig(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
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
}
