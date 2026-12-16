package com.lucas.salesapi.dto;

import java.math.BigDecimal;

public class VendorSalesSummaryResponse {

    private final Long sellerId;
    private final String sellerName;
    private final BigDecimal totalSales;
    private final BigDecimal dailyAverageSales;

    public VendorSalesSummaryResponse(Long sellerId, String sellerName, BigDecimal totalSales,
                                      BigDecimal dailyAverageSales) {
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.totalSales = totalSales;
        this.dailyAverageSales = dailyAverageSales;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public BigDecimal getDailyAverageSales() {
        return dailyAverageSales;
    }
}
