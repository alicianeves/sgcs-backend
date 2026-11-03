package br.com.centrosocial.sgcs.Models.Agenda;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "evento_titulo_lock")
@IdClass(EventoTituloLockId.class)
public class EventoTituloLock {
    @Id
    @Column(name = "proprietario_id", nullable = false)
    private Long proprietarioId;

    @Id
    @Column(name = "titulo_normalizado", nullable = false, length = 150)
    private String tituloNormalizado;

    protected EventoTituloLock() {
    }
}
