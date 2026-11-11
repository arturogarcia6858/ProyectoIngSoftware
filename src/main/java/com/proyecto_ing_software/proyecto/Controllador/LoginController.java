package com.proyecto_ing_software.proyecto.Controllador;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.WebAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.proyecto_ing_software.proyecto.repository.HabitacionesRepository;
import com.proyecto_ing_software.proyecto.repository.HotelesRepository;
import com.proyecto_ing_software.proyecto.repository.TiposHabitacionRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    @Autowired
    private HotelesRepository hotelesRepo;

    @Autowired
    private TiposHabitacionRepository tiposRepo;

    @Autowired
    private HabitacionesRepository habitacionesRepo;

    private void cargarCatalogoPublico(Model model) {
        var hoteles = hotelesRepo.findByActivo(true);
        var tipos = tiposRepo.findAll();
        var disponibles = habitacionesRepo.findHabitacionesDisponibles();
        model.addAttribute("hotelesPublicos", hoteles != null ? hoteles : Collections.emptyList());
        model.addAttribute("tiposPublicos", tipos != null ? tipos : Collections.emptyList());
        model.addAttribute("habitacionesDisponiblesPublicas",
                disponibles != null ? disponibles : Collections.emptyList());
    }

    @GetMapping({ "/", "/inicio" })
    public String mostrarInicio(Model model) {
        cargarCatalogoPublico(model);
        model.addAttribute("activeTab", "inicio");
        return "login";
    }

    @GetMapping("/login")
    public String mostrarLogin(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "tab", required = false) String tab,
            HttpServletRequest request,
            Model model) {

        cargarCatalogoPublico(model);

        if (error != null) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                AuthenticationException ex = (AuthenticationException) session
                        .getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
                if (ex != null) {
                    model.addAttribute("errorMessage", ex.getMessage());
                } else {
                    model.addAttribute("errorMessage", "Usuario o contraseña incorrectos.");
                }
            }
            model.addAttribute("activeTab", "login");
        } else {
            model.addAttribute("activeTab", tab != null ? tab : "login");
        }

        return "login";
    }

    @GetMapping("/registro/cliente")
    public String mostrarRegistroCliente(Model model) {
        cargarCatalogoPublico(model);
        model.addAttribute("activeTab", "registro");
        return "registro";
    }

    @GetMapping("/error")
    public String errorLogin() {
        return "error";
    }

    @GetMapping("/reset-password")
    public String mostrarResetPassword(@RequestParam(required = false) String token, Model model) {
        if (token == null || token.trim().isEmpty()) {
            return "redirect:/login";
        }
        model.addAttribute("token", token);
        return "reset-password"; // Retorna una nueva vista HTML
    }
}