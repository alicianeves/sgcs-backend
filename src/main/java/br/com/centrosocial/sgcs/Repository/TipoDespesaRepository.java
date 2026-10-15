package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.TipoDespesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TipoDespesaRepository extends JpaRepository<TipoDespesa, Long> {
    @Query("""
            select t from TipoDespesa t
            where (:status is null or t.status = :status)
              and (:busca is null or lower(t.nome) like lower(concat('%', :busca, '%')))
            order by lower(t.nome), t.id
            """)
    List<TipoDespesa> buscar(@Param("busca") String busca, @Param("status") Boolean status);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
