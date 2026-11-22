package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AtendimentoRestritoVersaoResponse(
        Long numeroVersao,
        TipoAtendimentoRestritoResponse tipo,
        LocalDate data,
        LocalTime horario,
        String relato,
        String observacoes,
        Long alteradoPorId,
        String alteradoPorNome,
        LocalDateTime dataAlteracao,
        String motivoAlteracao
) {
}
