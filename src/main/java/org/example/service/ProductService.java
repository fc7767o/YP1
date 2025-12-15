package org.example.service;


import org.example.dto.ProductDto;
import org.example.dto.ProductSizeDto;
import org.example.model.entity.Product;
import org.example.model.entity.ProductImage;
import org.example.model.entity.ProductSize;
import org.example.model.entity.ProductStatus;
import org.example.repository.ProductRepository;
import org.example.repository.ProductSizeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductSizeRepository productSizeRepository;

    public Page<Product> getActiveProducts(Pageable pageable) {
        return productRepository.findByStatus(ProductStatus.ACTIVE, pageable);
    }

    public Page<Product> getProductsWithFilters(String category, String brand,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                Pageable pageable) {
        return productRepository.findWithFilters(category, brand, minPrice, maxPrice, pageable);
    }

    public List<Product> searchProducts(String query) {
        return productRepository.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(query, query);
    }

    public Product getProductById(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Товар не найден"));
    }

    public ProductDto convertToDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setCategory(product.getCategory());
        dto.setBrand(product.getBrand());
        dto.setPrice(product.getPrice());
        dto.setColor(product.getColor());
        dto.setMaterial(product.getMaterial());
        dto.setStatus(product.getStatus().name());
        dto.setCreatedAt(product.getCreatedAt());

        // Размеры
        List<ProductSizeDto> sizeDtos = product.getSizes().stream()
                .map(this::convertSizeToDto)
                .collect(Collectors.toList());
        dto.setSizes(sizeDtos);

        // Изображения
        List<String> imageUrls = product.getImages().stream()
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());
        dto.setImageUrls(imageUrls);

        return dto;
    }

    private ProductSizeDto convertSizeToDto(ProductSize size) {
        ProductSizeDto dto = new ProductSizeDto();
        dto.setId(size.getId());
        dto.setSize(size.getSize());
        dto.setQuantity(size.getQuantity());
        return dto;
    }

    public ProductSize getProductSize(Long productId, BigDecimal size) {
        return productSizeRepository.findByProductIdAndSize(productId, size)
                .orElseThrow(() -> new RuntimeException("Размер не найден для данного товара"));
    }

    public void updateStock(Long productId, BigDecimal size, Integer quantityChange) {
        ProductSize productSize = getProductSize(productId, size);
        int newQuantity = productSize.getQuantity() + quantityChange;

        if (newQuantity < 0) {
            throw new RuntimeException("Недостаточно товара на складе");
        }

        productSize.setQuantity(newQuantity);
        productSizeRepository.save(productSize);
    }
}