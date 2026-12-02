package co.edu.udea.canastaverde.application.dto.response;

import java.time.Instant;

public record LoginResponse(String token, String tipo, Instant expiraEn, UsuarioResponse usuario) {

    public static LoginResponse bearer(String token, Instant expiraEn, UsuarioResponse usuario) {
        return new LoginResponse(token, "Bearer", expiraEn, usuario);
    }
}
