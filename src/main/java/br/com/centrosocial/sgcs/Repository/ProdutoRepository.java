package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    @Query("""
            select p from Produto p
            where (:status is null or p.status = :status)
              and (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
            order by lower(p.nome), p.id
            """)
    List<Produto> buscar(@Param("busca") String busca, @Param("status") Boolean status);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
