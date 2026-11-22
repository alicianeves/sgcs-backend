package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestrito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AtendimentoRestritoRepository extends JpaRepository<AtendimentoRestrito, Long> {
    Optional<AtendimentoRestrito> findByAutorOriginalIdAndChaveIdempotencia(Long autorId, String chaveIdempotencia);

    @Query(value = """
            select a from AtendimentoRestrito a
            join fetch a.pessoa p
            join fetch a.tipo t
            join fetch a.autorOriginal autor
            left join fetch p.familia familia
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:tipoId is null or t.id = :tipoId)
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            """,
            countQuery = """
            select count(a) from AtendimentoRestrito a
            join a.pessoa p
            join a.tipo t
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:tipoId is null or t.id = :tipoId)
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            """)
    Page<AtendimentoRestrito> buscar(@Param("busca") String busca,
                                     @Param("tipoId") Long tipoId,
                                     @Param("dataInicio") LocalDateTime dataInicio,
                                     @Param("dataFim") LocalDateTime dataFim,
                                     Pageable pageable);

    @Query("""
            select a from AtendimentoRestrito a
            join fetch a.pessoa p
            join fetch a.tipo t
            join fetch a.autorOriginal autor
            left join fetch a.atualizadoPor atualizador
            left join fetch p.familia familia
            where a.id = :id
            """)
    Optional<AtendimentoRestrito> buscarDetalhado(@Param("id") Long id);
}
