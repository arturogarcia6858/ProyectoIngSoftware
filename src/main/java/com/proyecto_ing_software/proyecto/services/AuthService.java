package com.proyecto_ing_software.proyecto.services;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.proyecto_ing_software.proyecto.dto.LoginRequest;
import com.proyecto_ing_software.proyecto.dto.RegistroRequest;
import com.proyecto_ing_software.proyecto.models.Rol;
import com.proyecto_ing_software.proyecto.models.Usuario;
import com.proyecto_ing_software.proyecto.repository.RolRepository;
import com.proyecto_ing_software.proyecto.repository.UsuarioRepository;
import com.proyecto_ing_software.proyecto.security.JwtUtil;

@Service
public class AuthService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    // 1. Registro de usuario nuevo
    public String registrarUsuario(RegistroRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("El correo electrónico ya está registrado.");
        }

        // Por defecto se registra como Huésped (asegúrate de tener este rol previamente
        // creado en la BD)
        Rol rolHuesped = rolRepository.findByNombre("ROLE_RECEPCIONISTA")
                .orElseThrow(() -> new RuntimeException("Error: Rol por defecto no encontrado."));

        String tokenVerificacion = UUID.randomUUID().toString();

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword())) // Encriptación con BCrypt
                .activo(false) // Inactivo hasta que verifique su correo
                .tokenVerificacion(tokenVerificacion)
                .rol(rolHuesped)
                .build();

        usuarioRepository.save(usuario);

        // Enviar correo de verificación
        emailService.enviarCorreoVerificacion(usuario.getEmail(), tokenVerificacion);

        return "Usuario registrado con éxito. Revisa tu correo electrónico para verificar la cuenta.";
    }

    // 2. Verificación de cuenta mediante el enlace del correo
    public String verificarCuenta(String token) {
        Usuario usuario = usuarioRepository.findAll().stream()
                .filter(u -> token.equals(u.getTokenVerificacion()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Token de verificación inválido o expirado."));

        usuario.setActivo(true);
        usuario.setTokenVerificacion(null);
        usuarioRepository.save(usuario);

        return "¡Cuenta verificada exitosamente! Ya puedes iniciar sesión.";
    }

    // 3. Inicio de sesión (Login)
    public String login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        final UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        return jwtUtil.generateToken(userDetails); // Devuelve el Token JWT
    }
}