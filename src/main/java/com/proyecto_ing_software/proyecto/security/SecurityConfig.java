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

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Rutas exclusivas del recepcionista / administrador (evalúa primero para
                        // blindar)
                        .requestMatchers("/administracion/**", "/hoteles/guardar", "/api/auth/registrar/admin/**")
                        .hasRole("RECEPCIONISTA")

                        // Rutas exclusivas del cliente/huésped
                        .requestMatchers("/cliente/**").hasRole("HUESPED")

                        .requestMatchers("/recepcion/**").hasRole("ADMINISTRADOR")

                        // Rutas públicas
                        .requestMatchers("/", "/inicio", "/api/auth/register", "/api/auth/verificar", "/api/auth/login",
                                "/login", "/registro/cliente", "/css/**", "/js/**", "/images/**", "/api/hotel/**")
                        .permitAll()

                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean esAdmin = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_RECEPCIONISTA"));

                            boolean esRecepcionistaMostrador = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));

                            if (esAdmin) {
                                response.sendRedirect("/administracion/index");
                            } else if (esRecepcionistaMostrador) {
                                response.sendRedirect("/recepcion/index");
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