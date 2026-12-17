package com.lucas.salesapi.dto;

import java.math.BigDecimal;

public record TopSellingProductResponse(Long productId, String productName, Long quantitySold,
                                        BigDecimal totalSales) {
}
