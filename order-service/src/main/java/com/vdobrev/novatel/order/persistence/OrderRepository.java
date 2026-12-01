package com.vdobrev.novatel.order.persistence;

import com.vdobrev.novatel.order.domain.Order;
import com.vdobrev.novatel.order.domain.OrderStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @EntityGraph(attributePaths = "statusHistory")
    Optional<Order> findWithHistoryById(UUID id);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
}
