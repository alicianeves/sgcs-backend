package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AtendimentoRestritoResponse(
        Long id,
        PessoaAtendimentoRestritoResponse pessoa,
        TipoAtendimentoRestritoResponse tipo,
        LocalDate data,
        LocalTime horario,
        String relato,
        String observacoes,
        Long autorOriginalId,
        String autorOriginalNome,
        Long atualizadoPorId,
        String atualizadoPorNome,
        Long versao,
        LocalDateTime dataCriacao,
        LocalDateTime dataAtualizacao
) {
}
