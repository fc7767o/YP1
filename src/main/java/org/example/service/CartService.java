package org.example.service;


import org.example.dto.AddToCartRequest;
import org.example.dto.CartItemDto;
import org.example.model.entity.*;
import org.example.repository.CartRepository;
import org.example.repository.CartItemRepository;
import org.example.repository.ProductSizeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductSizeRepository productSizeRepository;

    @Autowired
    private HttpSession httpSession;

    // Для неавторизованных пользователей
    public String getSessionId() {
        String sessionId = (String) httpSession.getAttribute("cartSessionId");
        if (sessionId == null) {
            sessionId = java.util.UUID.randomUUID().toString();
            httpSession.setAttribute("cartSessionId", sessionId);
        }
        return sessionId;
    }

    // Получение или создание корзины
    @Transactional
    public Cart getOrCreateCart(User user) {
        if (user != null) {
            // Для авторизованного пользователя
            Optional<Cart> existingCart = cartRepository.findByUser(user);
            return existingCart.orElseGet(() -> {
                Cart cart = new Cart(user);
                return cartRepository.save(cart);
            });
        } else {
            // Для неавторизованного пользователя
            String sessionId = getSessionId();
            Optional<Cart> existingCart = cartRepository.findBySessionId(sessionId);
            return existingCart.orElseGet(() -> {
                Cart cart = new Cart();
                cart.setSessionId(sessionId);
                return cartRepository.save(cart);
            });
        }
    }

    // Добавление товара в корзину
    @Transactional
    public CartItem addToCart(User user, AddToCartRequest request) {
        Cart cart = getOrCreateCart(user);
        Product product = productService.getProductById(request.getProductId());
        ProductSize size = productService.getProductSize(request.getProductId(), request.getSize());

        // Проверка наличия на складе
        if (size.getQuantity() < request.getQuantity()) {
            throw new RuntimeException("Недостаточно товара на складе. Доступно: " + size.getQuantity());
        }

        // Поиск существующего элемента в корзине
        Optional<CartItem> existingItem = cartItemRepository.findByCartAndProductAndSize(cart, product, size);

        if (existingItem.isPresent()) {
            // Обновление количества
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + request.getQuantity());
            return cartItemRepository.save(item);
        } else {
            // Создание нового элемента
            CartItem item = new CartItem(cart, product, size, request.getQuantity());
            return cartItemRepository.save(item);
        }
    }

    // Получение корзины
    @Transactional(readOnly = true)
    public List<CartItem> getCartItems(User user) {
        Cart cart = getOrCreateCart(user);
        return cartItemRepository.findByCart(cart);
    }

    // Обновление количества
    @Transactional
    public CartItem updateCartItemQuantity(User user, Long itemId, Integer quantity) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Элемент корзины не найден"));

        // Проверка, что элемент принадлежит корзине пользователя
        Cart cart = getOrCreateCart(user);
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Нет доступа к этому элементу корзины");
        }

        // Проверка наличия на складе
        if (item.getSize().getQuantity() < quantity) {
            throw new RuntimeException("Недостаточно товара на складе");
        }

        item.setQuantity(quantity);
        return cartItemRepository.save(item);
    }

    // Удаление элемента из корзины
    @Transactional
    public void removeCartItem(User user, Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Элемент корзины не найден"));

        // Проверка, что элемент принадлежит корзине пользователя
        Cart cart = getOrCreateCart(user);
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Нет доступа к этому элементу корзины");
        }

        cartItemRepository.delete(item);
    }

    // Очистка корзины
    @Transactional
    public void clearCart(User user) {
        Cart cart = getOrCreateCart(user);
        cartItemRepository.deleteByCart(cart);
    }

    // Слияние корзин (алгоритм из ТЗ, раздел 9)
    @Transactional
    public void mergeCarts(User user, String sessionId) {
        // Получаем локальную корзину (из сессии)
        Optional<Cart> localCartOpt = cartRepository.findBySessionId(sessionId);

        if (localCartOpt.isPresent()) {
            Cart localCart = localCartOpt.get();
            List<CartItem> localItems = cartItemRepository.findByCart(localCart);

            // Получаем или создаем корзину пользователя
            Cart userCart = getOrCreateCart(user);

            // Слияние
            for (CartItem localItem : localItems) {
                Optional<CartItem> existingItem = cartItemRepository.findByCartAndProductAndSize(
                        userCart, localItem.getProduct(), localItem.getSize());

                if (existingItem.isPresent()) {
                    // Суммируем количества
                    CartItem item = existingItem.get();
                    item.setQuantity(item.getQuantity() + localItem.getQuantity());
                    cartItemRepository.save(item);
                } else {
                    // Добавляем новый элемент
                    CartItem newItem = new CartItem(
                            userCart,
                            localItem.getProduct(),
                            localItem.getSize(),
                            localItem.getQuantity()
                    );
                    cartItemRepository.save(newItem);
                }
            }

            // Удаляем локальную корзину
            cartItemRepository.deleteByCart(localCart);
            cartRepository.delete(localCart);
        }
    }

    // Конвертация в DTO
    public List<CartItemDto> convertToDto(List<CartItem> items) {
        return items.stream().map(this::convertItemToDto).collect(Collectors.toList());
    }

    private CartItemDto convertItemToDto(CartItem item) {
        CartItemDto dto = new CartItemDto();
        dto.setId(item.getId());
        dto.setProductId(item.getProduct().getId());
        dto.setProductName(item.getProduct().getName());
        dto.setSize(item.getSize().getSize());
        dto.setQuantity(item.getQuantity());
        dto.setPrice(item.getProduct().getPrice());
        dto.setTotalPrice(item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));

        // Получаем первое изображение
        String imageUrl = item.getProduct().getImages().stream()
                .filter(ProductImage::getIsMain)
                .findFirst()
                .map(ProductImage::getImageUrl)
                .orElse(item.getProduct().getImages().isEmpty() ? "" : item.getProduct().getImages().get(0).getImageUrl());

        dto.setImageUrl(imageUrl);
        return dto;
    }

    // Расчет общей суммы
    public BigDecimal calculateTotal(List<CartItem> items) {
        return items.stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}