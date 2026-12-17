package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.SaleStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class SaleResponse {

    private final Long id;
    private final LocalDate saleDate;
    private final BigDecimal value;
    private final Long sellerId;
    private final String sellerName;
    private final SaleStatus status;
    private final List<SaleItemResponse> items;

    public SaleResponse(Long id, LocalDate saleDate, BigDecimal value, Long sellerId, String sellerName,
                        SaleStatus status, List<SaleItemResponse> items) {
        this.id = id;
        this.saleDate = saleDate;
        this.value = value;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.status = status;
        this.items = items;
    }

    public static SaleResponse fromEntity(Sale sale) {
        return new SaleResponse(
            sale.getId(),
            sale.getSaleDate(),
            sale.getValue(),
            sale.getSeller().getId(),
            sale.getSeller().getName(),
            sale.getStatus(),
            sale.getItems().stream().map(SaleItemResponse::fromEntity).toList()
        );
    }

    public Long getId() {
        return id;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getValue() {
        return value;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public List<SaleItemResponse> getItems() {
        return items;
    }
}
