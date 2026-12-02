package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends BusinessException {

    public BusinessRuleException(String mensaje) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "REGLA_DE_NEGOCIO", mensaje);
    }
}
