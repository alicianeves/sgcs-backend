package br.com.centrosocial.sgcs.DTO.Financeiro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TipoDespesaRequest(
        @NotBlank @Size(max = 150) String nome,
        @Size(max = 500) String descricao
) {
}
