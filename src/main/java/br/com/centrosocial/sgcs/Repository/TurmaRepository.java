package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.ProjetoReviver.Turma;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TurmaRepository extends JpaRepository<Turma, Long> {
    boolean existsByOficinaIdAndIdentificacaoIgnoreCase(Long oficinaId, String identificacao);
    boolean existsByOficinaIdAndIdentificacaoIgnoreCaseAndIdNot(Long oficinaId, String identificacao, Long id);
    long countByOficinaId(Long oficinaId);
    boolean existsByOficinaIdAndStatusTrue(Long oficinaId);
    boolean existsByInstrutorIdAndStatusTrue(Long instrutorId);
}
