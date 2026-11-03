package br.com.centrosocial.sgcs.Repository;

import br.com.centrosocial.sgcs.Models.Agenda.EventoTituloLock;
import br.com.centrosocial.sgcs.Models.Agenda.EventoTituloLockId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EventoTituloLockRepository extends JpaRepository<EventoTituloLock, EventoTituloLockId> {
    @Modifying
    @Query(value = """
            INSERT INTO evento_titulo_lock (proprietario_id, titulo_normalizado)
            VALUES (:proprietarioId, :titulo)
            ON DUPLICATE KEY UPDATE titulo_normalizado = :titulo
            """, nativeQuery = true)
    void garantir(@Param("proprietarioId") Long proprietarioId, @Param("titulo") String titulo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select l from EventoTituloLock l
            where l.proprietarioId = :proprietarioId and l.tituloNormalizado = :titulo
            """)
    Optional<EventoTituloLock> bloquear(@Param("proprietarioId") Long proprietarioId,
                                        @Param("titulo") String titulo);
}
