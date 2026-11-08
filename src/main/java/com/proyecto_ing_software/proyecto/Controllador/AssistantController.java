package com.proyecto_ing_software.proyecto.Controllador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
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

        if (request.prompt() != null && !request.prompt().isBlank()) {
            List<ConversacionUsuario> conversaciones = conversacionUsuarioRepository
                    .findByConversationId(conversationId);
            if (conversaciones != null && !conversaciones.isEmpty()) {
                ConversacionUsuario conv = conversaciones.get(0);
                // Si el título empieza con "Chat (", significa que es nuevo y hay que cambiarlo
                if (conv.getTitulo() != null && conv.getTitulo().startsWith("Chat (")) {
                    String nuevoTitulo = request.prompt().trim();
                    if (nuevoTitulo.length() > 35) {
                        nuevoTitulo = nuevoTitulo.substring(0, 32) + "...";
                    }
                    conv.setTitulo(nuevoTitulo);
                    conversacionUsuarioRepository.save(conv);
                }
            }
        }

        // 1. Generamos el contexto técnico (calendario + rol)
        StringBuilder contextoUsuario = construirContexto(authentication, conversationId, request.prompt());

        // 2. Obtenemos el cliente del modelo (Gemini u Ollama)
        ChatClient clienteActivo = clientResolver.resolve(request.model());

        // 3. Enviamos el prompt limpio del usuario al modelo,
        // inyectando el contexto de fechas y rol como una directiva de sistema temporal
        // para este turno,
        // evitando así que se contamine la burbuja visual del chat en la interfaz.
        return clienteActivo.prompt()
                .system(sp -> sp.text(contextoUsuario.toString())) // Contexto oculto solo para la IA
                .user(request.prompt()) // Mensaje limpio y real del usuario
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content()
                .onErrorResume(ex -> {
                    ex.printStackTrace();
                    try {
                        String syncResponse = clienteActivo.prompt()
                                .system(sp -> sp.text(contextoUsuario.toString()))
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

    private StringBuilder construirContexto(Authentication authentication, String conversationId,
            String promptUsuario) {
        StringBuilder sb = new StringBuilder();

        // 1. FECHA ACTUAL Y CALENDARIO DE LOS PRÓXIMOS 14 DÍAS
        LocalDate hoy = LocalDate.now();
        java.util.Locale localeMx = new java.util.Locale("es", "MX");
        java.time.format.DateTimeFormatter formatoDia = java.time.format.DateTimeFormatter
                .ofPattern("EEEE d 'de' MMMM 'de' yyyy", localeMx);

        sb.append("=================================================================\n");
        sb.append("FECHA ACTUAL DEL SERVIDOR (HOY): ").append(hoy).append(" (").append(hoy.format(formatoDia))
                .append(")\n");
        sb.append("MAÑANA ES: ").append(hoy.plusDays(1)).append(" (").append(hoy.plusDays(1).format(formatoDia))
                .append(")\n");
        sb.append("PASADO MAÑANA ES: ").append(hoy.plusDays(2)).append(" (").append(hoy.plusDays(2).format(formatoDia))
                .append(")\n");
        sb.append(
                "CALENDARIO EXACTO DE LOS PRÓXIMOS 14 DÍAS (Úsalo cuando digan 'hoy', 'mañana', 'el viernes', 'el sábado', etc.):\n");

        for (int i = 0; i <= 14; i++) {
            LocalDate fecha = hoy.plusDays(i);
            String nombreDia = fecha.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, localeMx);
            String etiqueta = (i == 0) ? " [HOY]" : (i == 1) ? " [MAÑANA]" : (i == 2) ? " [PASADO MAÑANA]" : "";
            sb.append(" - ").append(nombreDia.toUpperCase()).append(etiqueta)
                    .append(" = ").append(fecha).append("\n");
        }
        sb.append(
                "REGLA ESTRICTA DE FECHAS: NUNCA inventes fechas de otros meses. Usa SIEMPRE las fechas YYYY-MM-DD de esta lista.\n");
        sb.append("=================================================================\n\n");

        // 2. IDENTIFICAR USUARIO Y ROL EN SESIÓN
        Usuario usuario = null;
        if (authentication != null && authentication.isAuthenticated()) {
            usuario = usuarioRepository.findByEmail(authentication.getName()).orElse(null);
        }

        boolean esRecepcionista = false;
        boolean esGerente = false;

        if (usuario != null && usuario.getRol() != null && usuario.getRol().getNombre() != null) {
            String nombreRol = usuario.getRol().getNombre().toUpperCase();
            esGerente = nombreRol.contains("GERENTE");
            esRecepcionista = nombreRol.contains("RECEPCIONISTA") || nombreRol.contains("ADMIN");
        } else if (authentication != null) {
            esGerente = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().toUpperCase().contains("GERENTE"));
            esRecepcionista = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().toUpperCase().contains("RECEPCIONISTA")
                            || a.getAuthority().toUpperCase().contains("ADMIN"));
        }
        if (esGerente) {
            sb.append("ROL DEL USUARIO EN SESIÓN: GERENTE GENERAL (DIRECCIÓN ESTRATÉGICA)\n");
            sb.append("INSTRUCCIONES OBLIGATORIAS PARA EL ROL GERENTE:\n");
            sb.append("1. Estás asistiendo al Gerente General (")
                    .append(usuario != null ? usuario.getNombre() : "Gerente").append(").\n");
            sb.append(
                    "2. Tu función es actuar como un Consultor Senior de Inteligencia de Negocios (BI) y Revenue Management hotelero.\n");
            sb.append(
                    "3. Cuando el gerente pregunte por ingresos, ventas, comparativas entre años (2021-2026), ocupación, ADR, RevPAR, mejores meses o clientes VIP, SIEMPRE invoca las herramientas 'consultarMetricasGerencialesPorAnio' o 'consultarResumenMultianualYClientesVip' para responder con cifras exactas de la base de datos.\n");
            sb.append(
                    "4. Propón estrategias concretas de ajuste de tarifas (+10% en meses pico, -15% en meses bajos) y campañas de fidelización a clientes frecuentes.\n");
            sb.append("5. El Gerente General NO realiza reservaciones operativas en este chat.\n");
        } else if (esRecepcionista) {
            sb.append("ROL DEL USUARIO EN SESIÓN: RECEPCIONISTA\n");
            sb.append("INSTRUCCIONES OBLIGATORIAS PARA EL ROL RECEPCIONISTA:\n");
            sb.append("1. Estás asistiendo al recepcionista del hotel (")
                    .append(usuario != null ? usuario.getNombre() : "Recepcionista").append(").\n");
            sb.append("2. NUNCA uses el nombre ni el correo del recepcionista para registrar una reservación.\n");
            sb.append("3. Para crear una reservación, DEBES PEDIRLE AL RECEPCIONISTA TODOS LOS DATOS DEL CLIENTE:\n");
            sb.append("   - Nombre completo del cliente (nombreHuesped)\n");
            sb.append("   - Correo electrónico del cliente (correoHuesped)\n");
            sb.append("   - Teléfono del cliente (telefonoHuesped)\n");
            sb.append("   - Hotel, número de habitación, fecha de llegada, fecha de salida, adultos y niños.\n");
            sb.append("4. En el campo idUsuario envía null cuando seas RECEPCIONISTA.\n");
        } else if (usuario != null) {
            sb.append("ROL DEL USUARIO EN SESIÓN: HUESPED (CLIENTE LOGUEADO)\n");
            sb.append("DATOS DEL CLIENTE EN SESIÓN:\n");
            sb.append("- idUsuario: ").append(usuario.getIdUsuario()).append("\n");
            sb.append("- nombreHuesped: ").append(usuario.getNombre()).append("\n");
            sb.append("- correoHuesped: ").append(usuario.getEmail()).append("\n");
            sb.append("INSTRUCCIONES OBLIGATORIAS PARA EL ROL HUESPED:\n");
            sb.append("1. NO le pidas su nombre ni su correo electrónico, toma automáticamente nombreHuesped='")
                    .append(usuario.getNombre()).append("', correoHuesped='").append(usuario.getEmail())
                    .append("' e idUsuario=").append(usuario.getIdUsuario()).append(".\n");
            sb.append("2. Solo pídele los datos que falten (como teléfono, hotel, habitación y fechas).\n");
        }

        return sb;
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
        System.out.println("Correo conversaciones: " + email);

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

        System.out.println("Correo: " + email + "UID: " + chatId + "/n");

        if (!conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        jdbcTemplate.update("DELETE FROM spring_ai_chat_memory WHERE conversation_id = ?", chatId);
        conversacionUsuarioRepository.deleteById(chatId);

        return ResponseEntity.ok().build();
    }
}