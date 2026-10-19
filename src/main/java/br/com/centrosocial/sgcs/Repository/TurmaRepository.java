package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.ProjetoReviver.Turma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TurmaRepository extends JpaRepository<Turma, Long> {
    boolean existsByOficinaIdAndIdentificacaoIgnoreCase(Long oficinaId, String identificacao);
    boolean existsByOficinaIdAndIdentificacaoIgnoreCaseAndIdNot(Long oficinaId, String identificacao, Long id);
    long countByOficinaId(Long oficinaId);
    boolean existsByOficinaIdAndStatusTrue(Long oficinaId);
    boolean existsByInstrutorIdAndStatusTrue(Long instrutorId);

    Optional<Turma> findByIdAndOficinaId(Long id, Long oficinaId);

    @Query("""
            select t from Turma t
            join fetch t.instrutor
            where t.oficina.id = :oficinaId
              and (:status is null or t.status = :status)
              and (:busca is null or lower(t.identificacao) like lower(concat('%', :busca, '%')))
            order by case t.diaSemana
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SEGUNDA_FEIRA then 1
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.TERCA_FEIRA then 2
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.QUARTA_FEIRA then 3
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.QUINTA_FEIRA then 4
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SEXTA_FEIRA then 5
                when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SABADO then 6
                else 7 end,
                t.horarioInicio, lower(t.identificacao), t.id
            """)
    List<Turma> buscar(@Param("oficinaId") Long oficinaId,
                       @Param("busca") String busca,
                       @Param("status") Boolean status);

    @Query("""
            select t from Turma t
            join fetch t.oficina o
            join fetch t.instrutor
            where (:oficinaId is null or o.id = :oficinaId)
              and (:status is null or t.status = :status)
              and (:busca is null or lower(t.identificacao) like lower(concat('%', :busca, '%')))
            order by lower(o.nome),
                case t.diaSemana
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SEGUNDA_FEIRA then 1
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.TERCA_FEIRA then 2
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.QUARTA_FEIRA then 3
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.QUINTA_FEIRA then 4
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SEXTA_FEIRA then 5
                    when br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana.SABADO then 6
                    else 7 end,
                t.horarioInicio, lower(t.identificacao), t.id
            """)
    List<Turma> buscarTodas(@Param("busca") String busca,
                            @Param("oficinaId") Long oficinaId,
                            @Param("status") Boolean status);

    @Query("""
            select (count(t) > 0) from Turma t
            where t.instrutor.id = :instrutorId
              and t.diaSemana = :diaSemana
              and t.status = true
              and (:turmaId is null or t.id <> :turmaId)
              and t.horarioInicio < :horarioFim
              and t.horarioFim > :horarioInicio
            """)
    boolean existeConflito(@Param("instrutorId") Long instrutorId,
                           @Param("diaSemana") br.com.centrosocial.sgcs.Models.ProjetoReviver.DiaSemana diaSemana,
                           @Param("horarioInicio") LocalTime horarioInicio,
                           @Param("horarioFim") LocalTime horarioFim,
                           @Param("turmaId") Long turmaId);
}
