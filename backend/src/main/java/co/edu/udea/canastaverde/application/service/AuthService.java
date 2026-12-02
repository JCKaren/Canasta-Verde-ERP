package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.LoginRequest;
import co.edu.udea.canastaverde.application.dto.response.LoginResponse;
import co.edu.udea.canastaverde.application.dto.response.UsuarioResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    UsuarioResponse perfilActual();
}
