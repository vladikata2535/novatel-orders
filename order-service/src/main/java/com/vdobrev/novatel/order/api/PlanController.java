package com.vdobrev.novatel.order.api;

import com.vdobrev.novatel.order.api.OrderResponses.PlanView;
import com.vdobrev.novatel.order.domain.OrderService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans")
class PlanController {

    private final OrderService orderService;

    PlanController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    List<PlanView> list() {
        return orderService.plans().stream().map(OrderResponses::plan).toList();
    }
}
