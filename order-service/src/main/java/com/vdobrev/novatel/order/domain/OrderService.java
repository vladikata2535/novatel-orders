package com.vdobrev.novatel.order.domain;

import com.vdobrev.novatel.events.OrderCreated;
import com.vdobrev.novatel.order.messaging.OutboxWriter;
import com.vdobrev.novatel.order.persistence.OrderRepository;
import com.vdobrev.novatel.order.persistence.PlanRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final PlanRepository plans;
    private final OrderTimeline timeline;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    OrderService(OrderRepository orders, PlanRepository plans, OrderTimeline timeline, OutboxWriter outboxWriter,
                 Clock clock) {
        this.orders = orders;
        this.plans = plans;
        this.timeline = timeline;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Transactional
    public Order place(PlaceOrderCommand command) {
        var plan = plans.findById(command.planCode())
                .orElseThrow(() -> new UnknownPlanException(command.planCode()));
        var order = orders.save(Order.place(command.customerId(), plan, command.phoneNumber(), clock.instant()));
        var created = new OrderCreated(
                UUID.randomUUID(),
                order.getId(),
                order.getCreatedAt(),
                order.getCustomerId(),
                order.getPlanCode(),
                order.getMonthlyPrice(),
                order.getPhoneNumber());
        timeline.record(created);
        outboxWriter.append(created);
        return order;
    }

    @Transactional(readOnly = true)
    public Order find(UUID orderId) {
        return orders.findWithHistoryById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    @Transactional(readOnly = true)
    public Page<Order> find(OrderStatus status, Pageable pageable) {
        return status == null ? orders.findAll(pageable) : orders.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public List<Plan> plans() {
        return plans.findAllByOrderByMonthlyPriceAsc();
    }
}
