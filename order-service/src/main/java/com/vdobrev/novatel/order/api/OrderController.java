package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.order.api.OrderResponses.OrderAccepted;
import com.vdobrev.novatel.order.api.OrderResponses.OrderDetails;
import com.vdobrev.novatel.order.api.OrderResponses.OrderSummary;
import com.vdobrev.novatel.order.api.OrderResponses.PageView;
import com.vdobrev.novatel.order.domain.OrderService;
import com.vdobrev.novatel.order.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    private final OrderService orderService;
    private final OrderViews orderViews;
    private final LiveEventHub liveEvents;

    OrderController(OrderService orderService, OrderViews orderViews, LiveEventHub liveEvents) {
        this.orderService = orderService;
        this.orderViews = orderViews;
        this.liveEvents = liveEvents;
    }

    @PostMapping
    ResponseEntity<OrderAccepted> place(@Valid @RequestBody CreateOrderRequest request) {
        var order = orderService.place(request.toCommand());
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/orders/" + order.getId()))
                .body(new OrderAccepted(order.getId(), order.getStatus()));
    }

    @GetMapping("/{orderId}")
    OrderDetails get(@PathVariable UUID orderId) {
        return orderViews.details(orderId);
    }

    @GetMapping(path = "/{orderId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter stream(@PathVariable UUID orderId) {
        return liveEvents.subscribeToOrder(orderId);
    }

    @GetMapping
    PageView<OrderSummary> list(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return OrderResponses.page(orderService.find(status, pageable));
    }
}
