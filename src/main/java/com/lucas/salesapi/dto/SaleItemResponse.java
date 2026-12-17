package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.SaleHistoryItem;
import com.lucas.salesapi.domain.SaleItem;
import java.math.BigDecimal;

public record SaleItemResponse(Long productId, String productName, int quantity, BigDecimal unitPrice,
                               BigDecimal subtotal) {

    public static SaleItemResponse fromEntity(SaleItem item) {
        return new SaleItemResponse(
            item.getProduct().getId(),
            item.getProduct().getName(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getSubtotal()
        );
    }

    public static SaleItemResponse fromEntity(SaleHistoryItem item) {
        return new SaleItemResponse(
            item.getProductId(),
            item.getProductName(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
        );
    }
}
