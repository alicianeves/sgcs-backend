package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.Movimento;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MovimentoRepository extends JpaRepository<Movimento, Long> {
    List<Movimento> findByDoacaoIdOrderByIdAsc(Long doacaoId);

    @Query("""
            select coalesce(sum(case when m.natureza = ENTRADA_DOACAO then m.valor else -m.valor end), 0)
            from Movimento m where m.caixa.id = :caixaId
            """)
    BigDecimal calcularSaldo(Long caixaId);
}
