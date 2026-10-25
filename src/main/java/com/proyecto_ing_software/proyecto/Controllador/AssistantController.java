package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate; // <--- Importante
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.config.ClientResolver;

import jakarta.validation.constraints.NotBlank;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/hoteles")
public class AssistantController {

    private final ClientResolver clientResolver;
    private final JdbcTemplate jdbcTemplate; // <--- Declaramos el JdbcTemplate

    // Inyectamos ambos en el constructor
    public AssistantController(ClientResolver clientResolver, JdbcTemplate jdbcTemplate) {
        this.clientResolver = clientResolver;
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ChatRequest(
            @NotBlank String prompt,
            @NotBlank String model,
            @NotBlank String chatId) {
    }

    @PostMapping("/chat")
    public ResponseEntity<String> chatConAsistente(@RequestBody ChatRequest request) {
        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";

        String respuesta = clientResolver.resolve(request.model())
                .prompt(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)) // <--- Usamos el ID dinámico aquí
                                                                                    // también
                .call()
                .content();

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> streamConAsistente(@RequestBody ChatRequest request) {

        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";
        System.out.println("Modelo: " + request.model());

        return clientResolver.resolve(request.model())
                .prompt(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }

    @GetMapping("/chat/conversations")
    @ResponseBody
    public List<String> listarConversaciones() {
        String sql = "SELECT DISTINCT conversation_id FROM spring_ai_chat_memory ORDER BY timestamp DESC";
        System.out.println(jdbcTemplate.queryForList(sql, String.class));
        return jdbcTemplate.queryForList(sql, String.class);
    }

    @GetMapping("/chat/messages/{chatId}")
    @ResponseBody
    public List<java.util.Map<String, Object>> obtenerMensajesPorChat(
            @org.springframework.web.bind.annotation.PathVariable String chatId) {
        String sql = "SELECT content, type FROM spring_ai_chat_memory WHERE conversation_id = ? ORDER BY timestamp ASC";
        return jdbcTemplate.queryForList(sql, chatId);
    }
}