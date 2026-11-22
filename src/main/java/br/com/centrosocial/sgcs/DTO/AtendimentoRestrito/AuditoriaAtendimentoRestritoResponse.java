package br.com.centrosocial.sgcs.DTO.AtendimentoRestrito;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.OperacaoAuditoriaRestrita;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.ResultadoAuditoriaRestrita;

import java.time.LocalDateTime;

public record AuditoriaAtendimentoRestritoResponse(
        Long id,
        Long atendimentoId,
        Long atorId,
        String atorNome,
        OperacaoAuditoriaRestrita operacao,
        ResultadoAuditoriaRestrita resultado,
        LocalDateTime dataHora,
        String correlacao,
        String codigoResultado,
        Integer quantidadeResultados
) {
}
