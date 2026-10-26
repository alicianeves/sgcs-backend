package br.com.centrosocial.sgcs.DTO.CestaBasica;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ItemCestaRequest(
        @NotNull(message = "O produto é obrigatório.")
        Long produtoId,
        @NotNull(message = "A quantidade por cesta é obrigatória.")
        @Min(value = 1, message = "A quantidade por cesta deve ser maior que zero.")
        Integer quantidadePorCesta,
        boolean condicionadoDisponibilidade
) {
}

