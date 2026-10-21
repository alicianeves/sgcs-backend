package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProdutoRequest(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,
        @NotNull(message = "A categoria é obrigatória.")
        CategoriaProduto categoria,
        @NotNull(message = "O tipo de embalagem é obrigatório.")
        TipoEmbalagem tipoEmbalagem,
        @Size(max = 100, message = "A embalagem personalizada deve ter no máximo 100 caracteres.")
        String embalagemOutra,
        @DecimalMin(value = "0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter até 9 dígitos inteiros e 3 casas decimais.")
        BigDecimal quantidade,
        UnidadeMedida unidadeMedida,
        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String descricao
) {
}
