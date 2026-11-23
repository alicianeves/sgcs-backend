package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import java.time.LocalDateTime;

public record AtendimentosPorPessoaResponse(
        Long pessoaId,
        String nome,
        String familiaNome,
        Long quantidadeAtendimentos,
        LocalDateTime ultimoAtendimento
) { }
