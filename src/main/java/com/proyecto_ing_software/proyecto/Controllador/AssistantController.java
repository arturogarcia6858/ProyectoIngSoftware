package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.config.ClientResolver;
import com.proyecto_ing_software.proyecto.models.ConversacionUsuario;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ConversacionUsuarioRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;

import jakarta.validation.constraints.NotBlank;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/hoteles")
public class AssistantController {

    private final ClientResolver clientResolver;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Autowired
    private ConversacionUsuarioRepository conversacionUsuarioRepository;

    public AssistantController(ClientResolver clientResolver, JdbcTemplate jdbcTemplate) {
        this.clientResolver = clientResolver;
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ChatRequest(
            @NotBlank String prompt,
            @NotBlank String model,
            @NotBlank String chatId) {
    }

    public record ConversacionDTO(
            String conversationId,
            String titulo,
            String fechaHora) {
    }

    @PostMapping("/chat")
    public ResponseEntity<String> chatConAsistente(@RequestBody ChatRequest request, Authentication authentication) {
        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";

        StringBuilder contextoUsuario = construirContexto(authentication, conversationId, request.prompt());

        String respuesta = clientResolver.resolve(request.model())
                .prompt()
                .system(contextoUsuario.toString())
                .user(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping(value = "/chat/stream", produces = "text/plain;charset=UTF-8")
    public Flux<String> streamConAsistente(@RequestBody ChatRequest request, Authentication authentication) {
        String conversationId = request.chatId() != null ? request.chatId() : "default-chat";
        StringBuilder contextoUsuario = construirContexto(authentication, conversationId, request.prompt());

        return clientResolver.resolve(request.model())
                .prompt()
                .system(contextoUsuario.toString())
                .user(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content()
                .onErrorResume(ex -> {
                    ex.printStackTrace();
                    // Fallback síncrono si el stream de Ollama/Gemini se corta por chunking
                    try {
                        String syncResponse = clientResolver.resolve(request.model())
                                .prompt()
                                .system(contextoUsuario.toString())
                                .user(request.prompt())
                                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                                .call()
                                .content();
                        return Flux
                                .just(syncResponse != null ? syncResponse : "No se pudo obtener respuesta del modelo.");
                    } catch (Exception innerEx) {
                        innerEx.printStackTrace();
                        return Flux.just("Error al comunicar con el modelo de IA (" + request.model()
                                + "). Verifica que el servicio esté activo.");
                    }
                });
    }

    private StringBuilder construirContexto(Authentication authentication, String conversationId, String promptText) {
        StringBuilder contextoUsuario = new StringBuilder();
        if (authentication == null) {
            return contextoUsuario;
        }

        String email = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        List<Reservacion> reservaciones = reservacionRepository.findByUsuarioEmail(email);

        if (usuario != null) {
            String tituloMensaje = promptText != null ? promptText.trim() : "Nueva Conversación";
            if (tituloMensaje.length() > 32) {
                tituloMensaje = tituloMensaje.substring(0, 32) + "...";
            }

            ConversacionUsuario conv = conversacionUsuarioRepository.findById(conversationId).orElse(null);
            if (conv == null) {
                conv = new ConversacionUsuario(conversationId, usuario, tituloMensaje);
                conversacionUsuarioRepository.save(conv);
            } else if (conv.getTitulo() == null || conv.getTitulo().startsWith("Chat (")
                    || conv.getTitulo().equals("Nueva Conversación")) {
                conv.setTitulo(tituloMensaje);
                if (conv.getFechaCreacion() == null) {
                    conv.setFechaCreacion(LocalDateTime.now());
                }
                conversacionUsuarioRepository.save(conv);
            }

            contextoUsuario.append(String.format(
                    "Estás atendiendo al usuario '%s' (id_usuario: %d, correo: %s). " +
                            "Si solicita crear una reservación, usa automáticamente su id_usuario (%d), nombre y correo. ",
                    usuario.getNombre(), usuario.getIdUsuario(), usuario.getEmail(), usuario.getIdUsuario()));

            if (reservaciones == null || reservaciones.isEmpty()) {
                contextoUsuario.append("Actualmente no tiene reservaciones registradas.");
            } else {
                contextoUsuario.append("Sus reservaciones activas son: ");
                for (Reservacion r : reservaciones) {
                    contextoUsuario.append(String.format("[Folio: %s, Llegada: %s, Salida: %s, Estatus: %s] ",
                            r.getFolio(), r.getFechaLlegada(), r.getFechaSalida(), r.getEstatusPago()));
                }
            }
        }
        return contextoUsuario;
    }

    @GetMapping("/chat/conversations")
    @ResponseBody
    public List<ConversacionDTO> listarConversaciones(Authentication authentication) {
        if (authentication == null) {
            return Collections.emptyList();
        }
        String email = authentication.getName();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        return conversacionUsuarioRepository.findByUsuarioEmailOrderByFechaCreacionDesc(email)
                .stream()
                .map(c -> new ConversacionDTO(
                        c.getConversationId(),
                        c.getTitulo() != null ? c.getTitulo() : "Nueva Conversación",
                        c.getFechaCreacion() != null ? c.getFechaCreacion().format(formatter) : ""))
                .toList();
    }

    @GetMapping("/chat/messages/{chatId}")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> obtenerMensajesPorChat(
            @PathVariable String chatId,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String email = authentication.getName();

        if (!conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email)) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        List<Map<String, Object>> mensajes;
        try {
            String sql = "SELECT content, type FROM spring_ai_chat_memory WHERE conversation_id = ? ORDER BY timestamp ASC";
            mensajes = jdbcTemplate.queryForList(sql, chatId);
        } catch (Exception e) {
            // Fallback por si la tabla no tiene columna timestamp o sequence_id
            String sqlFallback = "SELECT content, type FROM spring_ai_chat_memory WHERE conversation_id = ?";
            mensajes = jdbcTemplate.queryForList(sqlFallback, chatId);
        }

        for (Map<String, Object> msg : mensajes) {
            String content = (String) msg.get("content");
            if (content != null && content.startsWith("[Contexto del sistema:")) {
                int cierre = content.indexOf("]\n\n");
                if (cierre != -1) {
                    msg.put("content", content.substring(cierre + 3));
                }
            }
        }

        return ResponseEntity.ok(mensajes);
    }

    @PostMapping("/chat/conversations/{chatId}")
    public ResponseEntity<?> eliminarConversacion(@PathVariable String chatId, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String email = authentication.getName();

        if (!conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        jdbcTemplate.update("DELETE FROM spring_ai_chat_memory WHERE conversation_id = ?", chatId);
        conversacionUsuarioRepository.deleteById(chatId);

        return ResponseEntity.ok().build();
    }
}