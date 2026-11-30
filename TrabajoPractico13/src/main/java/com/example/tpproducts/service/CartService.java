package com.example.tpproducts.service;

import com.example.tpproducts.dto.AddCartItemRequestDto;
import com.example.tpproducts.dto.CartItemResponseDto;
import com.example.tpproducts.dto.CartResponseDto;
import com.example.tpproducts.exception.ConflictException;
import com.example.tpproducts.exception.ResourceNotFoundException;
import com.example.tpproducts.model.Cart;
import com.example.tpproducts.model.CartItem;
import com.example.tpproducts.model.Product;
import com.example.tpproducts.repository.CartRepository;
import com.example.tpproducts.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public CartResponseDto createCart() {
        Cart saved = cartRepository.save(new Cart());
        return toResponseDto(saved);
    }

    @Transactional(readOnly = true)
    public CartResponseDto getCartById(Long cartId) {
        Cart cart = getCartOrThrow(cartId);
        return toResponseDto(cart);
    }

    @Transactional
    public CartResponseDto addItem(Long cartId, AddCartItemRequestDto dto) {
        Cart cart = getCartOrThrow(cartId);
        Product product = productRepository.findById(dto.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + dto.getProductId()));

        int availableStock = product.getStock() != null ? product.getStock() : 0;
        if (availableStock < dto.getQuantity()) {
            throw new ConflictException(
                    "Stock insuficiente para el producto " + product.getName()
                            + " (disponible: " + availableStock + ", solicitado: " + dto.getQuantity() + ")"
            );
        }

        CartItem existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            int newQuantity = existingItem.getQuantity() + dto.getQuantity();
            if (availableStock < newQuantity) {
                throw new ConflictException(
                        "Stock insuficiente para acumular " + newQuantity + " unidades de " + product.getName()
                );
            }
            existingItem.setQuantity(newQuantity);
        } else {
            CartItem newItem = new CartItem(product, dto.getQuantity());
            cart.addItem(newItem);
        }

        Cart saved = cartRepository.save(cart);
        return toResponseDto(saved);
    }

    private Cart getCartOrThrow(Long cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado con id: " + cartId));
    }

    private CartResponseDto toResponseDto(Cart cart) {
        List<CartItemResponseDto> itemDtos = cart.getItems().stream()
                .map(item -> new CartItemResponseDto(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getProduct().getPrice(),
                        item.getQuantity()
                ))
                .toList();

        return new CartResponseDto(cart.getId(), itemDtos);
    }
}