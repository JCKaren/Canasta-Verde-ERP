package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.ChatRequest;
import co.edu.udea.canastaverde.application.dto.response.ChatResponse;
import co.edu.udea.canastaverde.application.ia.chatbot.ChatbotService;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@PreAuthorize(Permisos.ASISTENTE_IA)
public class ChatbotController {

    private final ChatbotService chatbotService;

    @PostMapping
    public ChatResponse preguntar(@Valid @RequestBody ChatRequest request) {
        return chatbotService.responder(request);
    }
}
