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
                        // Rutas públicas (incluyendo el nuevo portal de inicio y API de habitaciones
                        // por hotel)
                        .requestMatchers("/", "/inicio", "/api/auth/**", "/login", "/registro/cliente",
                                "/css/**", "/js/**", "/images/**", "/api/hotel/**",
                                "/api/hoteles/chat**", "/api/auth/registrar/admin/**")
                        .permitAll()

                        // Rutas exclusivas del recepcionista
                        .requestMatchers("/administracion/**", "/hoteles/guardar").hasRole("RECEPCIONISTA")

                        // Rutas exclusivas del cliente/huésped
                        .requestMatchers("/cliente/**").hasRole("HUESPED")

                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean esRecepcionista = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_RECEPCIONISTA"));

                            if (esRecepcionista) {
                                response.sendRedirect("/administracion/index");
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