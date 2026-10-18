package br.com.centrosocial.sgcs.DTO.Agenda;

import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record EventoResponse(
        Long id,
        String titulo,
        TipoEvento tipo,
        String publicoAlvo,
        LocalDate dataInicio,
        LocalTime horarioInicio,
        LocalDate dataFim,
        LocalTime horarioFim,
        boolean diaInteiro,
        String local,
        String descricao,
        VisibilidadeEvento visibilidade,
        Long proprietarioId,
        String proprietarioNome,
        boolean podeGerenciar,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
