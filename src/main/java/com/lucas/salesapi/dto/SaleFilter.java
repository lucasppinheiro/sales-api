package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.SaleStatus;
import java.time.LocalDate;

/** Filtros da listagem de vendas; campos nulos são ignorados. */
public record SaleFilter(LocalDate startDate, LocalDate endDate, Long sellerId, SaleStatus status) {
}
