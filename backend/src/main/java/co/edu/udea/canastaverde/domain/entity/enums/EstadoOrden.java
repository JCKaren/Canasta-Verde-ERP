package co.edu.udea.canastaverde.domain.entity.enums;

import java.util.Set;

public enum EstadoOrden {
    PENDIENTE,
    APROBADA,
    RECIBIDA,
    CANCELADA;

    public Set<EstadoOrden> siguientesPermitidos() {
        return switch (this) {
            case PENDIENTE -> Set.of(APROBADA, CANCELADA);
            case APROBADA -> Set.of(RECIBIDA, CANCELADA);
            case RECIBIDA, CANCELADA -> Set.of();
        };
    }

    public boolean puedeTransitarA(EstadoOrden destino) {
        return siguientesPermitidos().contains(destino);
    }
}
