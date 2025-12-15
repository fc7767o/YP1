package org.example.repository;


import org.example.model.entity.Cart;
import org.example.model.entity.CartItem;
import org.example.model.entity.Product;
import org.example.model.entity.ProductSize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCart(Cart cart);
    Optional<CartItem> findByCartAndProductAndSize(Cart cart, Product product, ProductSize size);
    void deleteByCart(Cart cart);
}