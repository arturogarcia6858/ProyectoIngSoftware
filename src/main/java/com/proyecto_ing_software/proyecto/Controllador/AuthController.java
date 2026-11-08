package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto_ing_software.proyecto.dto.LoginRequest;
import com.proyecto_ing_software.proyecto.dto.RegistroRequest;
import com.proyecto_ing_software.proyecto.services.AuthService;

@Controller
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public String registrar(@ModelAttribute RegistroRequest request, RedirectAttributes redirectAttributes) {
        try {
            authService.registrarUsuario(request);
            redirectAttributes.addFlashAttribute("exito", "Usuario registrado con éxito. Verifica tu cuenta");
            return "redirect:/login";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/registro/cliente";
        }
    }

    @GetMapping("/verificar")
    public ResponseEntity<String> verificar(@RequestParam String token) {
        return ResponseEntity.ok(authService.verificarCuenta(token));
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