package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProdutoDuplicidadeResolver {
    private final ProdutoRepository produtoRepository;

    public ProdutoDuplicidadeResolver(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public Long buscarId(String chaveIdentificacao) {
        return produtoRepository.findByChaveIdentificacao(chaveIdentificacao)
                .map(produto -> produto.getId())
                .orElse(null);
    }
}
