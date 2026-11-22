package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record AtendimentoRestritoAtualizacaoRequest(
        @NotNull(message = "O tipo de atendimento é obrigatório.") Long tipoId,
        @NotNull(message = "A data é obrigatória.") LocalDate data,
        @NotNull(message = "O horário é obrigatório.") LocalTime horario,
        @NotBlank(message = "O relato é obrigatório.")
        @Size(max = 5000, message = "O relato deve ter no máximo 5000 caracteres.") String relato,
        @Size(max = 2000, message = "As observações devem ter no máximo 2000 caracteres.") String observacoes,
        @NotNull(message = "A versão atual é obrigatória.") Long versao,
        @NotBlank(message = "O motivo da alteração é obrigatório.")
        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres.") String motivoAlteracao
) {
}
