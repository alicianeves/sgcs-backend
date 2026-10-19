package br.com.centrosocial.sgcs.DTO.ProjetoReviver;

import br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record TurmaResponse(
        Long id,
        Long oficinaId,
        String oficinaNome,
        String identificacao,
        DiaSemana diaSemana,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        Long instrutorId,
        String instrutorNome,
        long quantidadeParticipantes,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
