package com.lucas.salesapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SellerRequest(
    @NotBlank(message = "O nome do vendedor deve ser informado.")
    @Size(max = 120, message = "O nome do vendedor deve possuir no maximo 120 caracteres.")
    @Schema(example = "Ana Ribeiro")
    String name
) {
}
