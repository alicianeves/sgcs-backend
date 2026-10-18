package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.ProjetoReviver.Oficina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OficinaRepository extends JpaRepository<Oficina, Long> {
    @Query("""
            select o from Oficina o
            where (:status is null or o.status = :status)
              and (:participacaoObrigatoria is null or o.participacaoObrigatoria = :participacaoObrigatoria)
              and (:busca is null or lower(o.nome) like lower(concat('%', :busca, '%')))
            order by lower(o.nome), o.id
            """)
    List<Oficina> buscar(@Param("busca") String busca,
                          @Param("status") Boolean status,
                          @Param("participacaoObrigatoria") Boolean participacaoObrigatoria);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
