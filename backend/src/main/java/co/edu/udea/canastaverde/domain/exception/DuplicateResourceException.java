package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String recurso, String campo, Object valor) {
        super(HttpStatus.CONFLICT, "RECURSO_DUPLICADO", "Ya existe %s con %s '%s'".formatted(recurso, campo, valor));
    }
}
