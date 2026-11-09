package br.com.centrosocial.sgcs.DTO.Financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DespesaResumoResponse(
        Long id,
        String descricao,
        TipoDespesaVinculadoResponse tipoDespesa,
        BigDecimal valor,
        LocalDate dataVencimento,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
