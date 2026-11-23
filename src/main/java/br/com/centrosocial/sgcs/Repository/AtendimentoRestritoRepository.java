package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentosPorPessoaResponse;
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
            join fetch a.autorOriginal autor
            left join fetch p.familia familia
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            """,
            countQuery = """
            select count(a) from AtendimentoRestrito a
            join a.pessoa p
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            """)
    Page<AtendimentoRestrito> buscar(@Param("busca") String busca,
                                     @Param("dataInicio") LocalDateTime dataInicio,
                                     @Param("dataFim") LocalDateTime dataFim,
                                     Pageable pageable);

    @Query(value = """
            select new br.com.centrosocial.sgcs.DTO.AtendimentoRestrito.AtendimentosPorPessoaResponse(
                p.id, p.nome, familia.nome, count(a), max(a.dataHoraAtendimento))
            from AtendimentoRestrito a
            join a.pessoa p
            left join p.familia familia
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            group by p.id, p.nome, familia.nome
            order by max(a.dataHoraAtendimento) desc, p.id desc
            """,
            countQuery = """
            select count(distinct p.id) from AtendimentoRestrito a
            join a.pessoa p
            where (:busca is null or lower(p.nome) like lower(concat('%', :busca, '%')))
              and (:dataInicio is null or a.dataHoraAtendimento >= :dataInicio)
              and (:dataFim is null or a.dataHoraAtendimento < :dataFim)
            """)
    Page<AtendimentosPorPessoaResponse> buscarAgrupados(@Param("busca") String busca,
            @Param("dataInicio") LocalDateTime dataInicio, @Param("dataFim") LocalDateTime dataFim,
            Pageable pageable);

    @Query(value = """
            select a from AtendimentoRestrito a
            join fetch a.pessoa p
            join fetch a.autorOriginal
            left join fetch p.familia
            where p.id = :pessoaId
            """, countQuery = """
            select count(a) from AtendimentoRestrito a where a.pessoa.id = :pessoaId
            """)
    Page<AtendimentoRestrito> buscarHistorico(@Param("pessoaId") Long pessoaId, Pageable pageable);

    @Query("""
            select a from AtendimentoRestrito a
            join fetch a.pessoa p
            join fetch a.autorOriginal autor
            left join fetch a.atualizadoPor atualizador
            left join fetch p.familia familia
            where a.id = :id
            """)
    Optional<AtendimentoRestrito> buscarDetalhado(@Param("id") Long id);
}
