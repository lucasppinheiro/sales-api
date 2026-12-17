package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.Product;
import java.math.BigDecimal;

public record ProductResponse(Long id, String name, BigDecimal price) {

    public static ProductResponse fromEntity(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getPrice());
    }
}
