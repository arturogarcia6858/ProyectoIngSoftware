package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ClienteController {
    @GetMapping("/cliente/index")
    public String indexCliente() {
        return "index-cliente";
    }
}
