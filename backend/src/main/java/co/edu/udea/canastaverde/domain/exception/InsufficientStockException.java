package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends BusinessException {

    public InsufficientStockException(String producto, int disponible, int solicitado) {
        super(HttpStatus.CONFLICT, "STOCK_INSUFICIENTE", "Stock insuficiente para '%s': disponible %d, solicitado %d".formatted(producto, disponible, solicitado));
    }
}
