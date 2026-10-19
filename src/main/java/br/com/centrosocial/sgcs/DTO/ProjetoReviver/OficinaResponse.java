package br.com.centrosocial.sgcs.DTO.ProjetoReviver;

import java.time.LocalDateTime;
import java.util.List;

public record OficinaResponse(
        Long id,
        String nome,
        String descricao,
        boolean participacaoObrigatoria,
        boolean status,
        long quantidadeTurmas,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao,
        List<TurmaResponse> turmas
) {
}
