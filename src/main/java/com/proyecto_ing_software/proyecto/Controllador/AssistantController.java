package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate; // <--- Importante
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.config.ClientResolver;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;

import jakarta.validation.constraints.NotBlank;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/hoteles")
public class AssistantController {

    private final ClientResolver clientResolver;
    private final JdbcTemplate jdbcTemplate; // <--- Declaramos el JdbcTemplate

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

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
    public Flux<String> streamConAsistente(@RequestBody ChatRequest request, Authentication authentication) {

        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";
        System.out.println("Modelo: " + request.model());

        // 1. Obtener la identidad y reservaciones del usuario autenticado
        String email = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        List<Reservacion> reservaciones = reservacionRepository.findByUsuarioEmail(email);

        // 2. Construir el contexto del usuario para que la IA lo reconozca
        StringBuilder contextoUsuario = new StringBuilder();
        if (usuario != null) {
            contextoUsuario
                    .append(String.format("[Contexto del sistema: Estás hablando con el usuario %s, con correo %s. ",
                            usuario.getNombre(), usuario.getEmail()));
            if (reservaciones.isEmpty()) {
                contextoUsuario.append("Actualmente no tiene reservaciones registradas.]\n\n");
            } else {
                contextoUsuario.append("Sus reservaciones actuales son: ").append(reservaciones.toString())
                        .append("]\n\n");
            }
        }

        // 3. Combinar el contexto con el prompt original del usuario sin alterar nada
        // más
        String promptFinal = contextoUsuario.toString() + request.prompt();

        return clientResolver.resolve(request.model())
                .prompt(promptFinal)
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