package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Financeiro.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DespesaRepository extends JpaRepository<Despesa, Long> {
}
