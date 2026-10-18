package br.com.centrosocial.sgcs.DTO.ProjetoReviver;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OficinaRequest(
        @NotBlank @Size(max = 150) String nome,
        @Size(max = 500) String descricao,
        @NotNull Boolean participacaoObrigatoria
) {
}
