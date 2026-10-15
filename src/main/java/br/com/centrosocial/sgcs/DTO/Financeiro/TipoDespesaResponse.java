package br.com.centrosocial.sgcs.DTO.Financeiro;

import java.time.LocalDateTime;

public record TipoDespesaResponse(
        Long id,
        String nome,
        String descricao,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
