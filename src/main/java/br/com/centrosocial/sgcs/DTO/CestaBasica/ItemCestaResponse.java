package br.com.centrosocial.sgcs.DTO.CestaBasica;

import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;

import java.math.BigDecimal;

public record ItemCestaResponse(
        Long id,
        Long produtoId,
        String produtoNome,
        CategoriaProduto categoria,
        TipoEmbalagem tipoEmbalagem,
        String embalagemOutra,
        BigDecimal quantidadeApresentacao,
        UnidadeMedida unidadeMedida,
        boolean produtoAtivo,
        Integer quantidadePrevista,
        boolean condicionadoDisponibilidade
) {
}

