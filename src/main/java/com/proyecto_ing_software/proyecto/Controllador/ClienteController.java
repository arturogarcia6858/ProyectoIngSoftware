package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller; // <-- ASEGÚRATE DE QUE SEA @Controller y NO @RestController
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.proyecto_ing_software.proyecto.models.ConversacionUsuario;
import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ConversacionUsuarioRepository;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;

@Controller // <-- Importante: Debe ser @Controller para que devuelva vistas HTML
@RequestMapping("/cliente")
public class ClienteController {

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ConversacionUsuarioRepository conversacionUsuarioRepository;

    @GetMapping("/index")
    public String indexCliente(Model model, Authentication authentication) {
        // 1. Obtenemos el correo del usuario logueado desde la sesión
        String email = authentication.getName();

        // 2. Buscamos sus reservaciones usando el correo
        List<Reservacion> reservaciones = reservacionRepository.findByUsuarioEmail(email);

        System.out.println(reservaciones);
        System.out.println("Email " + email);

        // 3. Mandamos la lista a la vista
        model.addAttribute("reservaciones", reservaciones);

        // 4. Retornamos el nombre de la plantilla HTML (asegúrate de que exista
        // index-cliente.html en templates/)
        return "index-cliente";
    }

    @GetMapping("/asistente/chat")
    public String cargarVistaChat(@RequestParam(required = false) String chatId,
            Authentication auth,
            Model model) {
        String email = auth.getName();
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();

        // 1. Si no viene un chatId en la URL (o dio clic en "+ Nuevo Chat"), generamos
        // uno nuevo
        if (chatId == null || chatId.isEmpty()) {
            chatId = UUID.randomUUID().toString();
            // Lo registramos a nombre de este usuario
            ConversacionUsuario nuevaConv = new ConversacionUsuario(
                    chatId,
                    usuario,
                    "Chat (" + chatId.substring(0, 8) + "...)");
            conversacionUsuarioRepository.save(nuevaConv);
        } else {
            // Validamos por seguridad que no intente abrir un chatId de otro usuario
            boolean esSuyo = conversacionUsuarioRepository.existsByConversationIdAndUsuarioEmail(chatId, email);
            if (!esSuyo) {
                return "redirect:/cliente/asistente/chat"; // Lo redirige a un chat nuevo propio
            }
        }

        // 2. Cargamos la lista de conversaciones EXCLUSIVA de este usuario para la
        // barra lateral izquierda
        List<ConversacionUsuario> misConversaciones = conversacionUsuarioRepository
                .findByUsuarioEmailOrderByFechaCreacionDesc(email);

        // 3. Cargamos los mensajes de este chatId desde tu ChatMemory de Spring AI
        // List<Message> mensajes = chatMemory.get(chatId, 100);

        model.addAttribute("chatIdActual", chatId);
        model.addAttribute("conversaciones", misConversaciones);
        // model.addAttribute("mensajes", mensajes);

        return "asistente-cliente";
    }
}