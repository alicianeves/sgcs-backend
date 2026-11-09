package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DespesaRepository extends JpaRepository<Despesa, Long> {
    @Query("""
            select d from Despesa d
            join fetch d.tipoDespesa t
            where (:busca is null or lower(d.descricao) like lower(concat('%', :busca, '%')))
              and (:tipoDespesaId is null or t.id = :tipoDespesaId)
              and (:dataInicio is null or d.dataVencimento >= :dataInicio)
              and (:dataFim is null or d.dataVencimento <= :dataFim)
              and (:status is null or d.status = :status)
            order by d.dataVencimento, lower(d.descricao), d.id
            """)
    List<Despesa> buscar(@Param("busca") String busca,
                         @Param("tipoDespesaId") Long tipoDespesaId,
                         @Param("dataInicio") LocalDate dataInicio,
                         @Param("dataFim") LocalDate dataFim,
                         @Param("status") Boolean status);
}
