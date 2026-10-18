package br.com.centrosocial.sgcs.DTO.ProjetoReviver;

import java.time.LocalDateTime;

public record OficinaResumoResponse(
        Long id,
        String nome,
        String descricao,
        boolean participacaoObrigatoria,
        boolean status,
        long quantidadeTurmas,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
