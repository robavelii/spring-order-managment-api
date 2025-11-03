package com.multipurpose.oms.dto;

import com.multipurpose.oms.model.Product;
import com.multipurpose.oms.model.ProductCategory;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDto {
    
    private UUID id;
    
    @NotBlank(message = "SKU is required")
    @Size(max = 50, message = "SKU must not exceed 50 characters")
    private String sku;
    
    @NotBlank(message = "Product name is required")
    @Size(max = 200, message = "Product name must not exceed 200 characters")
    private String name;
    
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
    
    @NotNull(message = "Category is required")
    private ProductCategory category;
    
    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    private BigDecimal price;
    
    @DecimalMin(value = "0.0", message = "Cost price must be non-negative")
    private BigDecimal costPrice;
    
    private String brand;
    private String model;
    private String size;
    private String color;
    private Double weight;
    private String imageUrl;
    private Boolean active;
    private Boolean featured;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Mapper methods
    public static ProductDto fromEntity(Product product) {
        return ProductDto.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .category(product.getCategory())
                .price(product.getPrice())
                .costPrice(product.getCostPrice())
                .brand(product.getBrand())
                .model(product.getModel())
                .size(product.getSize())
                .color(product.getColor())
                .weight(product.getWeight())
                .imageUrl(product.getImageUrl())
                .active(product.getActive())
                .featured(product.getFeatured())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
    
    public Product toEntity() {
        return Product.builder()
                .id(this.id)
                .sku(this.sku)
                .name(this.name)
                .description(this.description)
                .category(this.category)
                .price(this.price)
                .costPrice(this.costPrice)
                .brand(this.brand)
                .model(this.model)
                .size(this.size)
                .color(this.color)
                .weight(this.weight)
                .imageUrl(this.imageUrl)
                .active(this.active != null ? this.active : true)
                .featured(this.featured != null ? this.featured : false)
                .build();
    }
}
