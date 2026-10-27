package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String mostrarLogin() {
        return "login"; // Hace referencia a la plantilla login.html en src/main/resources/templates/
    }

    @GetMapping("/error")
    public String errorLogin() {
        return "error";
    }
}