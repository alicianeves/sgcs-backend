package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.TipoAtendimentoRestrito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TipoAtendimentoRestritoRepository extends JpaRepository<TipoAtendimentoRestrito, Long> {
    Optional<TipoAtendimentoRestrito> findByChaveNormalizada(String chaveNormalizada);
    boolean existsByChaveNormalizadaAndIdNot(String chaveNormalizada, Long id);
}
