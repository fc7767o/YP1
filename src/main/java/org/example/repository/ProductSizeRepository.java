package org.example.repository;


import org.example.model.entity.Product;
import org.example.model.entity.ProductSize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSizeRepository extends JpaRepository<ProductSize, Long> {
    List<ProductSize> findByProductId(Long productId);
    Optional<ProductSize> findByProductIdAndSize(Long productId, java.math.BigDecimal size);
    List<ProductSize> findByProduct(Product product);
}