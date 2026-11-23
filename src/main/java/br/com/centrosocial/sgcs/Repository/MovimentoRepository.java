package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.Movimento;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;

public interface MovimentoRepository extends JpaRepository<Movimento, Long> {
    @Query("select m from Movimento m where m.doacao.id = :doacaoId order by m.id")
    List<Movimento> findByDoacaoIdOrderByIdAsc(Long doacaoId);

    default BigDecimal calcularSaldo(Long caixaId) {
        return consultarTotais(caixaId).stream().map(TotalPorNatureza::efeitoNoSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    interface TotalPorNatureza {
        Movimento.Natureza getNatureza();
        BigDecimal getTotal();
        default BigDecimal efeitoNoSaldo() { return getNatureza().efeitoNoSaldo(getTotal()); }
    }

    @Query("""
            select m.natureza as natureza, sum(m.valor) as total
            from Movimento m where m.caixa.id = :caixaId
            group by m.natureza
            """)
    List<TotalPorNatureza> consultarTotais(Long caixaId);

    @EntityGraph(attributePaths = "registradoPor")
    @Query("""
            select m from Movimento m where m.caixa.id = :caixaId
            and (:inicio is null or m.dataMovimentacao >= :inicio)
            and (:fim is null or m.dataMovimentacao <= :fim)
            order by m.dataMovimentacao desc, m.id desc
            """)
    Page<Movimento> consultarHistorico(Long caixaId, LocalDate inicio, LocalDate fim, Pageable pageable);
}
