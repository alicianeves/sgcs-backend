package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.TipoAtendimentoRestrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TipoAtendimentoRestritoRepository extends JpaRepository<TipoAtendimentoRestrito, Long> {
    Optional<TipoAtendimentoRestrito> findByChaveNormalizada(String chaveNormalizada);
    boolean existsByChaveNormalizadaAndIdNot(String chaveNormalizada, Long id);

    @Query("""
            select t from TipoAtendimentoRestrito t
            where (:busca is null or lower(t.nome) like lower(concat('%', :busca, '%')))
              and (:status is null or t.status = :status)
            order by lower(t.nome), t.id
            """)
    List<TipoAtendimentoRestrito> buscar(@Param("busca") String busca, @Param("status") Boolean status);
}
