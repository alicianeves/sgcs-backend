package br.com.centrosocial.sgcs.DTO.ProjetoReviver;

import br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record TurmaRequest(
        @NotBlank(message = "A identificação da turma é obrigatória.")
        @Size(max = 150, message = "A identificação deve ter no máximo 150 caracteres.")
        String identificacao,
        @NotNull(message = "O dia da semana é obrigatório.") DiaSemana diaSemana,
        @NotNull(message = "O horário inicial é obrigatório.") LocalTime horarioInicio,
        @NotNull(message = "O horário final é obrigatório.") LocalTime horarioFim,
        @NotNull(message = "O instrutor é obrigatório.") Long instrutorId
) {
}
