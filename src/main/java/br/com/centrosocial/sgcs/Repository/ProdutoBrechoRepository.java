package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Brecho.CategoriaProdutoBrecho;
import br.com.centrosocial.sgcs.Models.Brecho.ProdutoBrecho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProdutoBrechoRepository extends JpaRepository<ProdutoBrecho, Long> {
    @Query("""
            select p from ProdutoBrecho p
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:categoria is null or p.categoria = :categoria)
              and (:status is null or p.status = :status)
              and (:disponivel is null
                   or (:disponivel = true and p.quantidadeRecebida > 0)
                   or (:disponivel = false and p.quantidadeRecebida <= 0))
            order by lower(p.nome), p.id
            """)
    List<ProdutoBrecho> buscar(@Param("busca") String busca,
                               @Param("categoria") CategoriaProdutoBrecho categoria,
                               @Param("status") Boolean status,
                               @Param("disponivel") Boolean disponivel);
}
