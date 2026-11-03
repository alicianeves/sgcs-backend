package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Agenda.Evento;
import br.com.centrosocial.sgcs.Models.Agenda.TipoEvento;
import br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    @Query("""
            select e from Evento e join fetch e.proprietario p
            where (e.visibilidade = br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento.PUBLICO or p.id = :usuarioId)
              and (:busca is null or lower(e.titulo) like lower(concat('%', :busca, '%')))
              and (:tipo is null or e.tipo = :tipo)
              and (:dataInicio is null or e.dataFim >= :dataInicio)
              and (:dataFim is null or e.dataInicio <= :dataFim)
              and (:status is null or e.status = :status)
              and (:visibilidade is null or e.visibilidade = :visibilidade)
            order by e.dataInicio, e.diaInteiro desc, e.horarioInicio, lower(e.titulo), e.id
            """)
    List<Evento> buscarVisiveis(@Param("usuarioId") Long usuarioId,
                                @Param("busca") String busca,
                                @Param("tipo") TipoEvento tipo,
                                @Param("dataInicio") LocalDate dataInicio,
                                @Param("dataFim") LocalDate dataFim,
                                @Param("status") Boolean status,
                                @Param("visibilidade") VisibilidadeEvento visibilidade);

    @Query("""
            select e from Evento e join fetch e.proprietario p
            where e.id = :id
              and (e.visibilidade = br.com.centrosocial.sgcs.Models.Agenda.VisibilidadeEvento.PUBLICO or p.id = :usuarioId)
            """)
    Optional<Evento> findVisivelById(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Query("select e from Evento e join fetch e.proprietario p where e.id = :id and p.id = :usuarioId")
    Optional<Evento> findProprioById(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Query("""
            select e from Evento e
            where e.proprietario.id = :proprietarioId
              and e.status = true
              and e.tituloNormalizado = :titulo
              and (:ignorarId is null or e.id <> :ignorarId)
            """)
    List<Evento> findAtivosParaConflito(@Param("proprietarioId") Long proprietarioId,
                                        @Param("titulo") String titulo,
                                        @Param("ignorarId") Long ignorarId);
}
