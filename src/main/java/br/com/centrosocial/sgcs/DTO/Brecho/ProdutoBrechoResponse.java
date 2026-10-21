package br.com.centrosocial.sgcs.DTO.Brecho;

import br.com.centrosocial.sgcs.Models.Brecho.CategoriaProdutoBrecho;
import br.com.centrosocial.sgcs.Models.Brecho.EstadoConservacaoProdutoBrecho;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProdutoBrechoResponse(
        Long id,
        String nome,
        CategoriaProdutoBrecho categoria,
        Integer quantidadeRecebida,
        Integer quantidadeDisponivel,
        boolean disponivel,
        String tamanho,
        EstadoConservacaoProdutoBrecho estadoConservacao,
        String descricao,
        BigDecimal valorSugerido,
        boolean status,
        LocalDateTime dataCriacao,
        LocalDateTime dataInativacao
) {
}
