package co.edu.udea.canastaverde.domain.exception;

import org.springframework.http.HttpStatus;

public class BranchAccessDeniedException extends BusinessException {

    public BranchAccessDeniedException(Long sucursalId) {
        super(HttpStatus.FORBIDDEN, "SUCURSAL_NO_AUTORIZADA", "No tiene permisos para operar sobre la sucursal %d".formatted(sucursalId));
    }
}
