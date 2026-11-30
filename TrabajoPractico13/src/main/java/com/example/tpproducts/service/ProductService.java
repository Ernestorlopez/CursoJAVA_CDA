package com.example.tpproducts.service;

import com.example.tpproducts.dto.ProductRequestDto;
import com.example.tpproducts.dto.ProductResponseDto;
import com.example.tpproducts.dto.ProductStockUpdateDto;
import com.example.tpproducts.exception.ResourceNotFoundException;
import com.example.tpproducts.model.Product;
import com.example.tpproducts.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDto> findAll(
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        String normalizedCategory = (category != null && !category.isBlank())
                ? category.trim()
                : null;

        return productRepository
                .findByFilters(normalizedCategory, minPrice, maxPrice, pageable)
                .map(this::toResponseDto);
    }

    @Transactional(readOnly = true)
    public ProductResponseDto findById(Long id) {
        Product product = getProductOrThrow(id);
        return toResponseDto(product);
    }

    @Transactional
    public ProductResponseDto create(ProductRequestDto dto) {
        Product product = new Product();
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setCategory(dto.getCategory());
        product.setPrice(dto.getPrice());
        product.setStock(dto.getStock());

        Product saved = productRepository.save(product);
        return toResponseDto(saved);
    }

    @Transactional
    public ProductResponseDto updateStock(Long id, ProductStockUpdateDto dto) {
        Product product = getProductOrThrow(id);
        int currentStock = product.getStock() != null ? product.getStock() : 0;
        product.setStock(currentStock + dto.getQuantity());
        Product saved = productRepository.save(product);
        return toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDto> searchByName(String name) {
        return productRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDto> findByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDto> findByPriceRange(BigDecimal min, BigDecimal max) {
        return productRepository.findByPriceBetween(min, max)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
    }

    private ProductResponseDto toResponseDto(Product product) {
        ProductResponseDto dto = new ProductResponseDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setCategory(product.getCategory());
        dto.setPrice(product.getPrice());
        dto.setStock(product.getStock());
        return dto;
    }
}