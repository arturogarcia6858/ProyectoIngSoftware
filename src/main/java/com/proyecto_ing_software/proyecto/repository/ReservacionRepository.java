package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Reservacion;

@Repository
public interface ReservacionRepository extends JpaRepository<Reservacion, Integer> {
    Reservacion findByFolio(String folio);

    List<Reservacion> findByUsuario_IdUsuario(Long idUsuario);

    List<Reservacion> findByUsuarioEmail(String email);
}
