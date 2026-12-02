package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String recurso, Object identificador) {
        super(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO","%s con identificador %s no existe".formatted(recurso, identificador));
    }
}
