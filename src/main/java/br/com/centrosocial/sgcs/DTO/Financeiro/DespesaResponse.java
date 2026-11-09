package br.com.centrosocial.sgcs.DTO.Financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DespesaResponse(
        Long id,
        String descricao,
        TipoDespesaVinculadoResponse tipoDespesa,
        BigDecimal valor,
        LocalDate dataVencimento,
        String observacoes,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
