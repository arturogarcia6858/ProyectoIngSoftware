package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.config.ClientResolver;

import jakarta.validation.constraints.NotBlank;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/hoteles")
public class AssistantController {
    private final ClientResolver clientResolver;

    public AssistantController(ClientResolver clientResolver) {
        this.clientResolver = clientResolver;
    }

    public record ChatRequest(
            @NotBlank String prompt,
            @NotBlank String model,
            @NotBlank String chatId) {
    }

    @PostMapping("/chat")
    public ResponseEntity<String> chatConAsistente(@RequestBody ChatRequest request) {
        String respuesta = clientResolver.resolve(request.model())
                .prompt(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, String.valueOf(1L)))
                .call()
                .content();

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> streamConAsistente(@RequestBody ChatRequest request) {

        // Si el usuario abre un chat nuevo y aún no tiene ID, puedes manejar un
        // respaldo o UUID por defecto en el cliente
        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";

        return clientResolver.resolve(request.model())
                .prompt(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)) // <--- Usamos el ID dinámico
                .stream()
                .content();
    }
}
