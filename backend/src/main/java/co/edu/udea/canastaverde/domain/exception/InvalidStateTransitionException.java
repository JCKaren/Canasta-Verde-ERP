package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class InvalidStateTransitionException extends BusinessException {

    public InvalidStateTransitionException(String entidad, Enum<?> actual, Enum<?> destino) {
        super(HttpStatus.CONFLICT, "TRANSICION_INVALIDA", "%s no puede pasar de %s a %s".formatted(entidad, actual, destino));
    }
}
