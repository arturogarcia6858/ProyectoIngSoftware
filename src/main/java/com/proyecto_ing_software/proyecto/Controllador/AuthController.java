package com.proyecto_ing_software.proyecto.Controllador;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto_ing_software.proyecto.dto.LoginRequest;
import com.proyecto_ing_software.proyecto.dto.RegistroRequest;
import com.proyecto_ing_software.proyecto.services.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<String> registrar(@RequestBody RegistroRequest request) {
        return ResponseEntity.ok(authService.registrarUsuario(request));
    }

    @GetMapping("/verificar")
    public ResponseEntity<String> verificar(@RequestParam String token) {
        return ResponseEntity.ok(authService.verificarCuenta(token));
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest request) {
        String tokenJwt = authService.login(request);
        return ResponseEntity.ok(tokenJwt);
    }
}