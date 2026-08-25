package com.proyecto_ing_software.proyecto.Controllador;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
@Controller
public class Controlador {
    @GetMapping("/")
    public String index(){
         return "index";
    }

    @GetMapping("/reservacion")
    public String reservacion(){
        return "reservacion";
    }
}
