package br.com.centrosocial.sgcs.Models.Agenda;

import java.io.Serializable;
import java.util.Objects;

public class EventoTituloLockId implements Serializable {
    private Long proprietarioId;
    private String tituloNormalizado;

    public EventoTituloLockId() {
    }

    public EventoTituloLockId(Long proprietarioId, String tituloNormalizado) {
        this.proprietarioId = proprietarioId;
        this.tituloNormalizado = tituloNormalizado;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof EventoTituloLockId that)) return false;
        return Objects.equals(proprietarioId, that.proprietarioId)
                && Objects.equals(tituloNormalizado, that.tituloNormalizado);
    }

    @Override
    public int hashCode() {
        return Objects.hash(proprietarioId, tituloNormalizado);
    }
}
