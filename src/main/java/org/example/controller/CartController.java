package org.example.controller;


import org.example.dto.AddToCartRequest;
import org.example.dto.CartItemDto;
import org.example.model.entity.User;
import org.example.service.CartService;
import org.example.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    private User getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        return userId != null ? userService.findById(userId) : null;
    }

    @GetMapping
    public ResponseEntity<?> getCart(HttpSession session) {
        User user = getCurrentUser(session);
        List<CartItemDto> items = cartService.convertToDto(cartService.getCartItems(user));
        BigDecimal total = cartService.calculateTotal(cartService.getCartItems(user));

        return ResponseEntity.ok(Map.of(
                "items", items,
                "total", total
        ));
    }

    @PostMapping("/add")
    public ResponseEntity<?> addToCart(@RequestBody AddToCartRequest request, HttpSession session) {
        User user = getCurrentUser(session);
        cartService.addToCart(user, request);
        return ResponseEntity.ok(Map.of("message", "Товар добавлен в корзину"));
    }

    @PutMapping("/{itemId}")
    public ResponseEntity<?> updateCartItem(@PathVariable Long itemId,
                                            @RequestParam Integer quantity,
                                            HttpSession session) {
        User user = getCurrentUser(session);
        cartService.updateCartItemQuantity(user, itemId, quantity);
        return ResponseEntity.ok(Map.of("message", "Количество обновлено"));
    }

    @DeleteMapping("/{itemId}")
    public ResponseEntity<?> removeCartItem(@PathVariable Long itemId, HttpSession session) {
        User user = getCurrentUser(session);
        cartService.removeCartItem(user, itemId);
        return ResponseEntity.ok(Map.of("message", "Товар удален из корзины"));
    }

    @DeleteMapping
    public ResponseEntity<?> clearCart(HttpSession session) {
        User user = getCurrentUser(session);
        cartService.clearCart(user);
        return ResponseEntity.ok(Map.of("message", "Корзина очищена"));
    }

    @PostMapping("/merge")
    public ResponseEntity<?> mergeCarts(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Пользователь не авторизован"));
        }

        User user = userService.findById(userId);
        String sessionId = (String) session.getAttribute("cartSessionId");

        if (sessionId != null) {
            cartService.mergeCarts(user, sessionId);
        }

        return ResponseEntity.ok(Map.of("message", "Корзины объединены"));
    }
}