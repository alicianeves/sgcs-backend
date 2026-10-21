package br.com.centrosocial.sgcs.DTO.Brecho;

import br.com.centrosocial.sgcs.Models.Brecho.CategoriaProdutoBrecho;
import br.com.centrosocial.sgcs.Models.Brecho.EstadoConservacaoProdutoBrecho;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProdutoBrechoRequest(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,
        @NotNull(message = "A categoria é obrigatória.")
        CategoriaProdutoBrecho categoria,
        @NotNull(message = "A quantidade recebida é obrigatória.")
        @DecimalMin(value = "0", inclusive = false, message = "A quantidade recebida deve ser maior que zero.")
        @DecimalMax(value = "2147483647", message = "A quantidade recebida excede o limite permitido.")
        @Digits(integer = 10, fraction = 0, message = "A quantidade recebida deve ser um número inteiro.")
        BigDecimal quantidadeRecebida,
        @Size(max = 50, message = "O tamanho deve ter no máximo 50 caracteres.")
        String tamanho,
        EstadoConservacaoProdutoBrecho estadoConservacao,
        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String descricao,
        @DecimalMin(value = "0", inclusive = false, message = "O valor sugerido deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor sugerido deve ter até 10 dígitos inteiros e 2 casas decimais.")
        BigDecimal valorSugerido
) {
}
