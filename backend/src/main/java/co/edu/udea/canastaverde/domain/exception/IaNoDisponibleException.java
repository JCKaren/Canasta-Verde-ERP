package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

/** El servicio de IA externo no respondió, no está configurado o rechazó la solicitud (RNF-08). */
public class IaNoDisponibleException extends BusinessException {

    public static final String MENSAJE = "Servicio de IA no disponible";

    public IaNoDisponibleException() {
        this(MENSAJE);
    }

    public IaNoDisponibleException(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "IA_NO_DISPONIBLE", mensaje);
    }
}
