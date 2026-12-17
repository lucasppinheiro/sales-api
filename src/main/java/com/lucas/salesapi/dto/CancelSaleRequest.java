package com.lucas.salesapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelSaleRequest(
    @NotBlank(message = "O motivo do cancelamento deve ser informado.")
    @Size(max = 255, message = "O motivo do cancelamento deve possuir no maximo 255 caracteres.")
    @Schema(example = "Cliente desistiu da compra")
    String reason
) {
}
