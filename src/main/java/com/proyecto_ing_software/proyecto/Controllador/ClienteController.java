package com.proyecto_ing_software.proyecto.Controllador;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller; // <-- ASEGÚRATE DE QUE SEA @Controller y NO @RestController
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.proyecto_ing_software.proyecto.models.Reservacion;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.ReservacionRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;

@Controller // <-- Importante: Debe ser @Controller para que devuelva vistas HTML
@RequestMapping("/cliente")
public class ClienteController {

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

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
    public String mostrarVistaChat(Authentication authentication, Model model) {
        String email = authentication.getName();

        // 1. Buscamos sus datos y reservaciones
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
        List<Reservacion> reservaciones = reservacionRepository.findByUsuarioEmail(email);

        // 2. Construir un texto con el contexto del usuario para la IA
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append(String.format("Estás chateando con el usuario %s, cuyo correo es %s.\n",
                usuario.getNombre(), usuario.getEmail()));

        if (reservaciones.isEmpty()) {
            contextBuilder.append("El usuario actualmente no tiene ninguna reservación registrada en el sistema.\n");
        } else {
            contextBuilder.append("El usuario cuenta con las siguientes reservaciones activas:\n");
            for (Reservacion r : reservaciones) {
                contextBuilder.append(String.format("- Folio: %s, Hotel: %s, Habitación: %s, Del %s al %s\n",
                        r.getFolio(), r.getHotel().getName(), r.getHabitacion().getNumero(), r.getFechaLlegada(),
                        r.getFechaSalida()));
            }
        }

        // 3. Pasar estos datos al modelo para que la vista HTML también los tenga si
        // los necesita
        model.addAttribute("usuario", usuario);
        model.addAttribute("reservaciones", reservaciones);

        // 4. (Opcional si usas chat client por API)
        // Puedes guardar este contexto en la sesión o inyectarlo en el advisor de
        // Spring AI para que la IA lo lea en cada mensaje.

        return "asistente-cliente";
    }
}