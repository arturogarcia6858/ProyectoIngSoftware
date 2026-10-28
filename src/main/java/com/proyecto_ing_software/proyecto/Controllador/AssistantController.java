package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

        if (authentication != null) {
            String email = authentication.getName();
            Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
            if (usuario != null && !conversacionUsuarioRepository.existsById(conversationId)) {
                String titulo = request.prompt().length() > 30
                        ? request.prompt().substring(0, 30) + "..."
                        : request.prompt();
                conversacionUsuarioRepository.save(new ConversacionUsuario(conversationId, usuario, titulo));
            }
        }

        String respuesta = clientResolver.resolve(request.model())
                .prompt()
                .user(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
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

        // 2. Guardar o actualizar el título con el primer mensaje real del usuario y su
        // fecha/hora
        if (usuario != null) {
            String tituloMensaje = request.prompt().trim();
            if (tituloMensaje.length() > 32) {
                tituloMensaje = tituloMensaje.substring(0, 32) + "...";
            }

            ConversacionUsuario conv = conversacionUsuarioRepository.findById(conversationId).orElse(null);
            if (conv == null) {
                conv = new ConversacionUsuario(conversationId, usuario, tituloMensaje);
                conversacionUsuarioRepository.save(conv);
            } else if (conv.getTitulo() == null || conv.getTitulo().startsWith("Chat (")
                    || conv.getTitulo().equals("Nueva Conversación")) {
                // Si se había creado antes con "Chat (2f6d...)", lo actualizamos con el primer
                // mensaje
                conv.setTitulo(tituloMensaje);
                if (conv.getFechaCreacion() == null) {
                    conv.setFechaCreacion(LocalDateTime.now());
                }
                conversacionUsuarioRepository.save(conv);
            }
        }

        // 3. Construir el contexto del sistema para que la IA reconozca al cliente y su
        // ID
        StringBuilder contextoUsuario = new StringBuilder();
        if (usuario != null) {
            contextoUsuario.append(String.format(
                    "Estás atendiendo al cliente '%s' (id_usuario: %d, correo: %s). " +
                            "Si solicita crear una reservación, usa automáticamente su id_usuario (%d), nombre y correo. ",
                    usuario.getNombre(), usuario.getIdUsuario(), usuario.getEmail(), usuario.getIdUsuario()));

            if (reservaciones.isEmpty()) {
                contextoUsuario.append("Actualmente no tiene reservaciones registradas.");
            } else {
                contextoUsuario.append("Sus reservaciones activas son: ");
                for (Reservacion r : reservaciones) {
                    contextoUsuario.append(String.format("[Folio: %s, Llegada: %s, Salida: %s, Estatus: %s] ",
                            r.getFolio(), r.getFechaLlegada(), r.getFechaSalida(), r.getEstatusPago()));
                }
            }
        }

        // 4. Pasamos el contexto por .system() y el mensaje limpio por .user()
        // Así spring_ai_chat_memory solo guarda el texto limpio del usuario
        return clientResolver.resolve(request.model())
                .prompt()
                .system(contextoUsuario.toString())
                .user(request.prompt())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }

    // 5. Devuelve SOLO los conversation_id que pertenecen al usuario autenticado
    // 5. Devuelve el ID, el título (primer mensaje) y la fecha/hora formateada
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

    // 6. Devuelve los mensajes verificando primero que el chat pertenezca al
    // usuario en sesión
    @GetMapping("/chat/messages/{chatId}")
    @ResponseBody
    public ResponseEntity<List<Map<String, Object>>> obtenerMensajesPorChat(
            @PathVariable String chatId,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String email = authentication.getName();

        // Validar que el usuario sea dueño de esta conversación
        if (!conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.emptyList());
        }

        String sql = "SELECT content, type FROM spring_ai_chat_memory WHERE conversation_id = ? ORDER BY sequence_id ASC, timestamp ASC";
        List<Map<String, Object>> mensajes = jdbcTemplate.queryForList(sql, chatId);

        // Limpiar cualquier mensaje antiguo que haya guardado "[Contexto del sistema:
        // ...]" en el texto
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

    // 7. Eliminar una conversación y sus mensajes asociados
    @PostMapping("/chat/conversations/{chatId}")
    public ResponseEntity<?> eliminarConversacion(@PathVariable String chatId, Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String email = authentication.getName();

        // Validar que el chat pertenezca al usuario antes de borrarlo
        if (!conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 1. Borrar los mensajes de la tabla interna de Spring AI
        jdbcTemplate.update("DELETE FROM spring_ai_chat_memory WHERE conversation_id = ?", chatId);

        // 2. Borrar el registro de la relación con el usuario
        conversacionUsuarioRepository.deleteById(chatId);

        return ResponseEntity.ok().build();
    }
}
