package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;

import java.time.LocalDateTime;
import java.util.List;

public record CestaResponse(
        Long id,
        String identificacao,
        ModalidadeCesta modalidade,
        TamanhoCesta tamanho,
        String descricao,
        String observacoes,
        Integer totalUnidadesPrevistas,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao,
        List<ItemCestaResponse> itens
) {
}

