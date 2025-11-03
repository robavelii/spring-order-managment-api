package com.multipurpose.oms.service;

import com.multipurpose.oms.config.CacheConfig;
import com.multipurpose.oms.dto.ProductDto;
import com.multipurpose.oms.exception.ResourceAlreadyExistsException;
import com.multipurpose.oms.exception.ResourceNotFoundException;
import com.multipurpose.oms.model.Product;
import com.multipurpose.oms.model.ProductCategory;
import com.multipurpose.oms.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service for managing products
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public Page<ProductDto> getAllProducts(Pageable pageable) {
        log.debug("Fetching all products with pagination: {}", pageable);
        return productRepository.findAll(pageable).map(ProductDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto> getActiveProducts(Pageable pageable) {
        log.debug("Fetching active products with pagination: {}", pageable);
        return productRepository.findByActiveTrue(pageable).map(ProductDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto> getFeaturedProducts(Pageable pageable) {
        log.debug("Fetching featured products");
        return productRepository.findByFeaturedTrue(pageable).map(ProductDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto> getProductsByCategory(ProductCategory category, Pageable pageable) {
        log.debug("Fetching products by category: {}", category);
        return productRepository.findByCategory(category, pageable).map(ProductDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto> searchProducts(String keyword, Pageable pageable) {
        log.debug("Searching products with keyword: {}", keyword);
        return productRepository.searchProducts(keyword, pageable).map(ProductDto::fromEntity);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.PRODUCTS_CACHE, key = "#id")
    public ProductDto getProductById(UUID id) {
        log.debug("Fetching product with id: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return ProductDto.fromEntity(product);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.PRODUCTS_CACHE, key = "'sku:' + #sku")
    public ProductDto getProductBySku(String sku) {
        log.debug("Fetching product with SKU: {}", sku);
        Product product = productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "SKU", sku));
        return ProductDto.fromEntity(product);
    }

    @Transactional
    public ProductDto createProduct(ProductDto productDto) {
        log.debug("Creating new product with SKU: {}", productDto.getSku());
        
        // Check if SKU already exists
        if (productRepository.existsBySku(productDto.getSku())) {
            throw new ResourceAlreadyExistsException("Product", "SKU", productDto.getSku());
        }

        Product product = productDto.toEntity();
        Product savedProduct = productRepository.save(product);
        
        log.info("Created new product with id: {}", savedProduct.getId());
        return ProductDto.fromEntity(savedProduct);
    }

    @Transactional
    @CachePut(value = CacheConfig.PRODUCTS_CACHE, key = "#id")
    public ProductDto updateProduct(UUID id, ProductDto productDto) {
        log.debug("Updating product with id: {}", id);
        
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        // Check if SKU is being changed and if new SKU already exists
        if (!product.getSku().equals(productDto.getSku()) && 
            productRepository.existsBySku(productDto.getSku())) {
            throw new ResourceAlreadyExistsException("Product", "SKU", productDto.getSku());
        }

        // Update product fields
        product.setSku(productDto.getSku());
        product.setName(productDto.getName());
        product.setDescription(productDto.getDescription());
        product.setCategory(productDto.getCategory());
        product.setPrice(productDto.getPrice());
        product.setCostPrice(productDto.getCostPrice());
        product.setBrand(productDto.getBrand());
        product.setModel(productDto.getModel());
        product.setSize(productDto.getSize());
        product.setColor(productDto.getColor());
        product.setWeight(productDto.getWeight());
        product.setImageUrl(productDto.getImageUrl());
        
        if (productDto.getActive() != null) {
            product.setActive(productDto.getActive());
        }
        if (productDto.getFeatured() != null) {
            product.setFeatured(productDto.getFeatured());
        }

        Product updatedProduct = productRepository.save(product);
        log.info("Updated product with id: {}", id);
        
        return ProductDto.fromEntity(updatedProduct);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.PRODUCTS_CACHE, key = "#id")
    public void deleteProduct(UUID id) {
        log.debug("Deleting product with id: {}", id);
        
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product", "id", id);
        }
        
        productRepository.deleteById(id);
        log.info("Deleted product with id: {}", id);
    }

    @Transactional
    @CachePut(value = CacheConfig.PRODUCTS_CACHE, key = "#id")
    public ProductDto deactivateProduct(UUID id) {
        log.debug("Deactivating product with id: {}", id);
        
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        
        product.setActive(false);
        Product updatedProduct = productRepository.save(product);
        
        log.info("Deactivated product with id: {}", id);
        return ProductDto.fromEntity(updatedProduct);
    }
}
