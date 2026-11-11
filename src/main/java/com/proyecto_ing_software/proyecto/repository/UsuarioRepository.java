package com.proyecto_ing_software.proyecto.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto_ing_software.proyecto.models.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    Boolean existsByEmail(String email);

    Boolean existsByEmailAndIdUsuarioNot(String email, Long idUsuario);

    List<Usuario> findByRolNombre(String nombreRol);

    Optional<Usuario> findByTokenRecuperacion(String token);
}