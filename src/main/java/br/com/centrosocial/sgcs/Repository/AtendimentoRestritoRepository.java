package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.AtendimentoRestrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AtendimentoRestritoRepository extends JpaRepository<AtendimentoRestrito, Long> {
    Optional<AtendimentoRestrito> findByAutorOriginalIdAndChaveIdempotencia(Long autorId, String chaveIdempotencia);
}
