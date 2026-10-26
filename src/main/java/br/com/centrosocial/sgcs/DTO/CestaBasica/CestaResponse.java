package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.ModalidadeCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.SubtipoCesta;
import br.com.centrosocial.sgcs.Models.CestaBasica.TamanhoCesta;

import java.time.LocalDateTime;
import java.util.List;

public record CestaResponse(
        Long id,
        String identificacao,
        String identificacaoAnterior,
        ModalidadeCesta modalidade,
        TamanhoCesta tamanho,
        SubtipoCesta subtipo,
        String descricao,
        String observacoes,
        Integer totalUnidadesPrevistas,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao,
        List<ItemCestaResponse> itens
) {
}

