package com.lucas.salesapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SaleItemRequest(
    @NotNull(message = "O id do produto deve ser informado.")
    @Schema(example = "1")
    Long productId,

    @NotNull(message = "A quantidade deve estar entre 1 e 9999.")
    @Min(value = 1, message = "A quantidade deve estar entre 1 e 9999.")
    @Max(value = 9999, message = "A quantidade deve estar entre 1 e 9999.")
    @Schema(example = "2")
    Integer quantity
) {
}
