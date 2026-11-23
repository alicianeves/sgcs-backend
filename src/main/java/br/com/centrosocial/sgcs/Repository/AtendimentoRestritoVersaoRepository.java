package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestritoVersao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AtendimentoRestritoVersaoRepository extends JpaRepository<AtendimentoRestritoVersao, Long> {
    java.util.Optional<AtendimentoRestritoVersao> findByAtendimentoIdAndNumeroVersao(Long atendimentoId, Long numeroVersao);

    @Query("""
            select v from AtendimentoRestritoVersao v
            left join fetch v.tipo
            join fetch v.alteradoPor
            where v.atendimento.id = :atendimentoId
            order by v.numeroVersao desc
            """)
    List<AtendimentoRestritoVersao> buscarVersoes(@Param("atendimentoId") Long atendimentoId);
}
