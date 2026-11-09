package br.com.centrosocial.sgcs.DTO.Financeiro;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DespesaAtualizacaoRequest(
        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 150, message = "A descrição deve ter no máximo 150 caracteres.")
        String descricao,
        @NotNull(message = "O tipo de despesa é obrigatório.")
        Long tipoDespesaId,
        @NotNull(message = "O valor é obrigatório.")
        @DecimalMin(value = "0", inclusive = false, message = "O valor deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor deve ter no máximo duas casas decimais.")
        BigDecimal valor,
        @NotNull(message = "A data de vencimento é obrigatória.")
        LocalDate dataVencimento,
        @Size(max = 1000, message = "As observações devem ter no máximo 1000 caracteres.")
        String observacoes
) {
}
