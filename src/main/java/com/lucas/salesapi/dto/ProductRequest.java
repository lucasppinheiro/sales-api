package com.lucas.salesapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
    @NotBlank(message = "O nome do produto deve ser informado.")
    @Size(max = 120, message = "O nome do produto deve possuir no maximo 120 caracteres.")
    @Schema(example = "Teclado mecânico")
    String name,

    @NotNull(message = "O preco do produto deve ser informado.")
    @Positive(message = "O preco do produto deve ser maior que zero.")
    @Digits(integer = 7, fraction = 2,
        message = "O preco do produto deve ser de ate 9999999.99, com no maximo 2 casas decimais.")
    @Schema(example = "349.90")
    BigDecimal price
) {
}
