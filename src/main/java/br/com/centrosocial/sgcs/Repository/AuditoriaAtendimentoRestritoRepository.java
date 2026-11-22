package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AuditoriaAtendimentoRestrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditoriaAtendimentoRestritoRepository extends JpaRepository<AuditoriaAtendimentoRestrito, Long> {
    @Query("""
            select a from AuditoriaAtendimentoRestrito a
            join fetch a.ator
            left join fetch a.atendimento
            where a.atendimento.id = :atendimentoId
            order by a.dataHora desc, a.id desc
            """)
    List<AuditoriaAtendimentoRestrito> buscarPorAtendimento(@Param("atendimentoId") Long atendimentoId);
}
