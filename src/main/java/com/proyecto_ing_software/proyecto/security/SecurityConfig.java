package com.proyecto_ing_software.proyecto.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        System.out.println("INICIO DE SESIÓN");
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Rutas exclusivas del administrador (ROLE_RECEPCIONISTA)
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/administracion/**", "/hoteles/guardar", "/api/auth/registrar/admin/**")
                        .hasRole("RECEPCIONISTA")

                        // Rutas exclusivas del recepcionista de mostrador (ROLE_ADMINISTRADOR)
                        .requestMatchers("/recepcion/**").hasRole("ADMINISTRADOR")

                        // NUEVO: Rutas exclusivas del Gerente General (ROLE_GERENTE)
                        .requestMatchers("/gerencia/**").hasRole("GERENTE")

                        // Rutas exclusivas del cliente/huésped
                        .requestMatchers("/cliente/**").hasRole("HUESPED")

                        // Rutas públicas
                        .requestMatchers("/", "/inicio", "/api/auth/register", "/api/auth/verificar", "/api/auth/login",
                                "/login", "/registro/cliente", "/css/**", "/js/**", "/images/**", "/api/hotel/**",
                                "/api/auth/recuperar", "/reset-password", "/api/auth/actualizar-password")
                        .permitAll()

                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean esAdmin = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_RECEPCIONISTA"));

                            boolean esRecepcionistaMostrador = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));

                            boolean esGerente = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_GERENTE"));

                            if (esAdmin) {
                                response.sendRedirect("/administracion/reservacion");
                            } else if (esRecepcionistaMostrador) {
                                response.sendRedirect("/recepcion/index");
                            } else if (esGerente) {
                                response.sendRedirect("/gerencia/dashboard");
                            } else {
                                response.sendRedirect("/cliente/index");
                            }
                        })
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}