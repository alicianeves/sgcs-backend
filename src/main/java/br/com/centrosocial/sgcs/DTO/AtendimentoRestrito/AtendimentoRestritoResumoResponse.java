package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AtendimentoRestritoResumoResponse(
        Long id,
        PessoaAtendimentoRestritoResponse pessoa,
        LocalDate data,
        LocalTime horario,
        Long responsavelId,
        String responsavelNome,
        Long versao,
        LocalDateTime dataCriacao,
        LocalDateTime dataAtualizacao
) {
}
