package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AuditoriaAtendimentoRestrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaAtendimentoRestritoRepository extends JpaRepository<AuditoriaAtendimentoRestrito, Long> {
    List<AuditoriaAtendimentoRestrito> findByAtendimentoIdOrderByDataHoraDesc(Long atendimentoId);
}
