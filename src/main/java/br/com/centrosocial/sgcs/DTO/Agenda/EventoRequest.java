package br.com.centrosocial.sgcs.DTO.Agenda;

import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record EventoRequest(
        @NotBlank @Size(max = 150) String titulo,
        @NotNull TipoEvento tipo,
        @Size(max = 150) String publicoAlvo,
        @NotNull LocalDate dataInicio,
        LocalTime horarioInicio,
        @NotNull LocalDate dataFim,
        LocalTime horarioFim,
        @NotNull Boolean diaInteiro,
        @Size(max = 150) String local,
        @Size(max = 1000) String descricao,
        @NotNull VisibilidadeEvento visibilidade
) {
}
