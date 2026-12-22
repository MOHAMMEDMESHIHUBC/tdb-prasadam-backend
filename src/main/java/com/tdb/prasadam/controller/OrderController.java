package com.tdb.prasadam.controller;

import com.tdb.prasadam.dto.OrderRequest;
import com.tdb.prasadam.dto.OrderResponse;
import com.tdb.prasadam.dto.OrderSearchRequest;
import com.tdb.prasadam.dto.PageResponse;
import com.tdb.prasadam.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/temples/{templeId}/orders")
    public ResponseEntity<OrderResponse> place(@PathVariable Long templeId, @Valid @RequestBody OrderRequest request) {
        OrderResponse order = orderService.place(templeId, request);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    @GetMapping("/temples/{templeId}/orders")
    public PageResponse<OrderResponse> search(@PathVariable Long templeId,
                                              @Valid @ModelAttribute OrderSearchRequest request) {
        return orderService.search(templeId, request);
    }

    @GetMapping("/orders/{orderId}")
    public OrderResponse get(@PathVariable Long orderId) {
        return orderService.get(orderId);
    }

    @PostMapping("/orders/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable Long orderId) {
        return orderService.cancel(orderId);
    }
}
