package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDate;

public record PessoaAtendimentoRestritoResponse(
        Long id,
        String nome,
        String cpfMascarado,
        LocalDate dataNascimento,
        Long familiaId,
        String familiaNome
) {
}
