package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProdutoResponse(
        Long id,
        String nome,
        CategoriaProduto categoria,
        TipoEmbalagem tipoEmbalagem,
        String embalagemOutra,
        BigDecimal quantidade,
        UnidadeMedida unidadeMedida,
        String descricao,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
