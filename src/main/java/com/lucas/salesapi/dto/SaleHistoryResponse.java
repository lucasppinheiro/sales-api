package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.SaleHistory;
import com.lucas.salesapi.domain.SaleHistoryAction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record SaleHistoryResponse(SaleHistoryAction action, String reason, Instant changedAt, PreviousSale previous) {

    public record PreviousSale(LocalDate saleDate, BigDecimal value, Long sellerId, String sellerName) {
    }

    public static SaleHistoryResponse fromEntity(SaleHistory history) {
        return new SaleHistoryResponse(
            history.getAction(),
            history.getReason(),
            history.getChangedAt(),
            new PreviousSale(
                history.getPreviousSaleDate(),
                history.getPreviousValue(),
                history.getPreviousSellerId(),
                history.getPreviousSellerName()
            )
        );
    }
}
