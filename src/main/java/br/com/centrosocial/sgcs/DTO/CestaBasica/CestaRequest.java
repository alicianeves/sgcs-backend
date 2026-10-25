package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CestaRequest(
        @NotBlank(message = "A identificação é obrigatória.")
        @Size(max = 150, message = "A identificação deve ter no máximo 150 caracteres.")
        String identificacao,
        @NotNull(message = "A modalidade é obrigatória.")
        ModalidadeCesta modalidade,
        TamanhoCesta tamanho,
        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String descricao,
        @Size(max = 1000, message = "As observações devem ter no máximo 1000 caracteres.")
        String observacoes,
        @NotEmpty(message = "Adicione ao menos um produto à composição.")
        List<@Valid ItemCestaRequest> itens
) {
}

