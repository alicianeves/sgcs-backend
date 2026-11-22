package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDateTime;

public record TipoAtendimentoRestritoResponse(
        Long id,
        String nome,
        String descricao,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
