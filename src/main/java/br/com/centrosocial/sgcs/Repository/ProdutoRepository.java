package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    @Query("""
            select p from Produto p
            where (:status is null or p.status = :status)
              and (:categoria is null or p.categoria = :categoria)
              and (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
            order by lower(p.nome), p.tipoEmbalagem, p.quantidade, p.id
            """)
    List<Produto> buscar(@Param("busca") String busca,
                         @Param("categoria") CategoriaProduto categoria,
                         @Param("status") Boolean status);

    Optional<Produto> findByChaveIdentificacao(String chaveIdentificacao);
}
