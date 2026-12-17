package com.lucas.salesapi.dto;

import java.time.LocalDate;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class SaleRequest {

    @NotNull(message = "A data da venda deve ser informada.")
    @PastOrPresent(message = "A data da venda nao pode estar no futuro.")
    @Schema(example = "2026-12-10")
    private LocalDate saleDate;

    @NotNull(message = "O id do vendedor deve ser informado.")
    @Positive(message = "O id do vendedor deve ser maior que zero.")
    @Schema(example = "1")
    private Long sellerId;

    // Com estes limites e o preço máximo do produto, o total sempre cabe em NUMERIC(15,2).
    @Valid
    @NotNull(message = "A venda deve ter de 1 a 100 itens.")
    @Size(min = 1, max = 100, message = "A venda deve ter de 1 a 100 itens.")
    private List<@NotNull(message = "O item deve ser informado.") SaleItemRequest> items;

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDate saleDate) {
        this.saleDate = saleDate;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public List<SaleItemRequest> getItems() {
        return items;
    }

    public void setItems(List<SaleItemRequest> items) {
        this.items = items;
    }
}
