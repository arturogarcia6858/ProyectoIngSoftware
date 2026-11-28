package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto_ing_software.proyecto.dto.LoginRequest;
import com.proyecto_ing_software.proyecto.dto.RegistroRequest;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.services.AuthService;
import com.proyecto_ing_software.proyecto.services.EmailService;

@Controller
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // 1. Recibe el correo y envía el enlace
    @PostMapping("/recuperar")
    public String solicitarRecuperacion(@RequestParam String email, RedirectAttributes redirectAttributes) {
        java.util.Optional<com.proyecto_ing_software.proyecto.models.Usuario> usuarioOpt = usuarioRepository
                .findByEmail(email);

        System.out.println("\nHola, solicitarRecuperacion :)\n");

        if (usuarioOpt.isPresent()) {
            com.proyecto_ing_software.proyecto.models.Usuario usuario = usuarioOpt.get();
            String token = java.util.UUID.randomUUID().toString();
            usuario.setTokenRecuperacion(token);
            usuarioRepository.save(usuario);
            emailService.enviarCorreoRecuperacion(email, token);
        }

        // Siempre mostramos éxito por seguridad (para no revelar qué correos existen)
        redirectAttributes.addFlashAttribute("exito", "Si el correo existe, se ha enviado un enlace de recuperación.");
        return "redirect:/login";
    }

    // 2. Procesa la nueva contraseña desde el formulario del enlace
    @PostMapping("/actualizar-password")
    public String actualizarPassword(@RequestParam String token, @RequestParam String password,
            @RequestParam String confirmPassword, RedirectAttributes redirectAttributes) {
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Las contraseñas no coinciden.");
            return "redirect:/reset-password?token=" + token;
        }

        java.util.Optional<com.proyecto_ing_software.proyecto.models.Usuario> usuarioOpt = usuarioRepository
                .findByTokenRecuperacion(token);

        if (usuarioOpt.isPresent()) {
            com.proyecto_ing_software.proyecto.models.Usuario usuario = usuarioOpt.get();
            usuario.setPassword(passwordEncoder.encode(password));
            usuario.setTokenRecuperacion(null); // Invalidamos el token
            usuarioRepository.save(usuario);
            redirectAttributes.addFlashAttribute("exito",
                    "Tu contraseña ha sido actualizada correctamente. Ya puedes iniciar sesión.");
            return "redirect:/login";
        }

        redirectAttributes.addFlashAttribute("error", "El enlace es inválido o ha expirado.");
        return "redirect:/login";
    }

    @PostMapping("/register")
    public String registrar(@ModelAttribute RegistroRequest request, RedirectAttributes redirectAttributes) {
        System.out.println("Hola, registrar cuenta\n");
        try {
            authService.registrarUsuario(request);
            redirectAttributes.addFlashAttribute("exito", "Usuario registrado con éxito. Verifica tu cuenta");
            return "redirect:/login";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorRegistro", "El correo ya está registrado");
            return "redirect:/registro/cliente";
        }
    }

    @GetMapping("/verificar")
    public String verificar(@RequestParam(required = false) String token, Model model) {
        if (token == null || token.isBlank()) {
            model.addAttribute("verificado", false);
            model.addAttribute("mensaje", "El enlace de verificación no es válido.");
            return "cuenta-verificada";
        }
        try {
            String mensaje = authService.verificarCuenta(token);
            model.addAttribute("verificado", true);
            model.addAttribute("mensaje", mensaje);
        } catch (RuntimeException e) {
            model.addAttribute("verificado", false);
            model.addAttribute("mensaje", "El enlace de verificación es inválido o ya fue utilizado.");
        }
        return "cuenta-verificada";
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest request) {
        String tokenJwt = authService.login(request);
        System.out.println("\nLogin: " + request.getEmail() + "\n");

        return ResponseEntity.ok(tokenJwt);
    }

    @PostMapping("/registrar/admin")
    public ResponseEntity<String> registarAdmin(@RequestBody RegistroRequest request) {
        return ResponseEntity.ok(authService.registrarUsuario(request));
    }
}