package org.example.controller;


import org.example.dto.CreateOrderRequest;
import org.example.dto.OrderDto;
import org.example.model.entity.Order;
import org.example.model.entity.User;
import org.example.service.OrderService;
import org.example.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserService userService;

    private User getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new RuntimeException("Пользователь не авторизован");
        }
        return userService.findById(userId);
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@Valid @RequestBody CreateOrderRequest request, HttpSession session) {
        User user = getCurrentUser(session);
        Order order = orderService.createOrder(user, request);
        OrderDto dto = orderService.convertToDto(order);
        return ResponseEntity.ok(dto);
    }

    @GetMapping
    public ResponseEntity<?> getUserOrders(HttpSession session) {
        User user = getCurrentUser(session);
        List<Order> orders = orderService.getUserOrders(user);
        List<OrderDto> dtos = orders.stream()
                .map(orderService::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<?> getOrder(@PathVariable Long orderId, HttpSession session) {
        User user = getCurrentUser(session);
        Order order = orderService.getOrderById(orderId, user);
        OrderDto dto = orderService.convertToDto(order);
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/{orderId}/status")
    public ResponseEntity<?> updateOrderStatus(@PathVariable Long orderId,
                                               @RequestParam String status,
                                               HttpSession session) {
        User user = getCurrentUser(session);
       org.example.model.entity.OrderStatus orderStatus =
                org.example.model.entity.OrderStatus.valueOf(status.toUpperCase());

        Order order = orderService.updateOrderStatus(orderId, orderStatus, user);
        OrderDto dto = orderService.convertToDto(order);
        return ResponseEntity.ok(dto);
    }
}