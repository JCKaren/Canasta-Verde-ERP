package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.LoginRequest;
import co.edu.udea.canastaverde.application.dto.response.LoginResponse;
import co.edu.udea.canastaverde.application.dto.response.UsuarioResponse;
import co.edu.udea.canastaverde.application.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UsuarioResponse perfil() {
        return authService.perfilActual();
    }
}
