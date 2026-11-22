package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestritoVersao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AtendimentoRestritoVersaoRepository extends JpaRepository<AtendimentoRestritoVersao, Long> {
    List<AtendimentoRestritoVersao> findByAtendimentoIdOrderByNumeroVersaoDesc(Long atendimentoId);
}
