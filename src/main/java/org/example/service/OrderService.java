package org.example.service;


import org.example.dto.CreateOrderRequest;
import org.example.dto.OrderDto;
import org.example.dto.OrderItemDto;
import org.example.model.entity.*;
import org.example.repository.OrderRepository;
import org.example.repository.OrderItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductService productService;

    // Создание заказа
    @Transactional
    public Order createOrder(User user, CreateOrderRequest request) {
        // Получаем корзину пользователя
        List<CartItem> cartItems = cartService.getCartItems(user);

        if (cartItems.isEmpty()) {
            throw new RuntimeException("Корзина пуста");
        }

        // Проверяем наличие всех товаров
        for (CartItem item : cartItems) {
            if (item.getSize().getQuantity() < item.getQuantity()) {
                throw new RuntimeException("Недостаточно товара на складе: " + item.getProduct().getName());
            }
        }

        // Рассчитываем общую сумму
        BigDecimal totalAmount = cartService.calculateTotal(cartItems);

        // Создаем заказ
        Order order = new Order(user, totalAmount);
        order.setShippingAddress(request.getShippingAddress());
        order.setPaymentMethod(request.getPaymentMethod());
        order.setStatus(OrderStatus.CREATED);

        Order savedOrder = orderRepository.save(order);

        // Создаем элементы заказа и списываем со склада
        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = new OrderItem(
                    savedOrder,
                    cartItem.getProduct(),
                    cartItem.getSize(),
                    cartItem.getQuantity(),
                    cartItem.getProduct().getPrice()
            );
            orderItemRepository.save(orderItem);

            // Списание со склада
            productService.updateStock(
                    cartItem.getProduct().getId(),
                    cartItem.getSize().getSize(),
                    -cartItem.getQuantity()
            );
        }

        // Очищаем корзину
        cartService.clearCart(user);

        return savedOrder;
    }

    // Получение заказов пользователя
    @Transactional(readOnly = true)
    public List<Order> getUserOrders(User user) {
        return orderRepository.findByUser(user);
    }

    // Получение заказа по ID
    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Заказ не найден"));

        // Проверка, что заказ принадлежит пользователю (или пользователь - админ)
        if (!order.getUser().getId().equals(user.getId()) &&
                !user.getRole().equals(Role.ADMIN) &&
                !user.getRole().equals(Role.MANAGER)) {
            throw new RuntimeException("Нет доступа к этому заказу");
        }

        return order;
    }

    // Обновление статуса заказа
    @Transactional
    public Order updateOrderStatus(Long orderId, OrderStatus status, User user) {
        Order order = getOrderById(orderId, user);

        // Только админ или менеджер могут менять статус
        if (!user.getRole().equals(Role.ADMIN) && !user.getRole().equals(Role.MANAGER)) {
            throw new RuntimeException("Недостаточно прав для изменения статуса");
        }

        order.setStatus(status);
        return orderRepository.save(order);
    }

    // Конвертация в DTO
    public OrderDto convertToDto(Order order) {
        OrderDto dto = new OrderDto();
        dto.setId(order.getId());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setStatus(order.getStatus().name());
        dto.setShippingAddress(order.getShippingAddress());
        dto.setPaymentMethod(order.getPaymentMethod());
        dto.setCreatedAt(order.getCreatedAt());

        List<OrderItemDto> itemDtos = order.getItems().stream()
                .map(this::convertItemToDto)
                .collect(Collectors.toList());
        dto.setItems(itemDtos);

        return dto;
    }

    private OrderItemDto convertItemToDto(OrderItem item) {
        OrderItemDto dto = new OrderItemDto();
        dto.setId(item.getId());
        dto.setProductId(item.getProduct().getId());
        dto.setProductName(item.getProduct().getName());
        dto.setSize(item.getSize().getSize());
        dto.setQuantity(item.getQuantity());
        dto.setPrice(item.getPrice());
        dto.setTotalPrice(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        return dto;
    }
}