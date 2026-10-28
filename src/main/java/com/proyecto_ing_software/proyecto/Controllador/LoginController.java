package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.WebAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String mostrarLogin(@RequestParam(value = "error", required = false) String error,
            HttpServletRequest request,
            Model model) {

        // Si la URL tiene el parámetro ?error, buscamos la excepción en la sesión
        if (error != null) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                // Extraemos la excepción guardada por Spring Security
                AuthenticationException ex = (AuthenticationException) session
                        .getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
                if (ex != null) {
                    // Pasamos el mensaje exacto a la vista (ej. "La cuenta no ha sido
                    // verificada...")
                    model.addAttribute("errorMessage", ex.getMessage());
                } else {
                    // Mensaje genérico por si no hay un mensaje específico
                    model.addAttribute("errorMessage", "Usuario o contraseña incorrectos.");
                }
            }
        }

        return "login"; // Tu archivo login.html
    }

    @GetMapping("/error")
    public String errorLogin() {
        return "error";
    }
}