package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Hoteles;

@Repository
public interface HotelesRepository extends JpaRepository<Hoteles, Integer>{
    @Query("SELECT h.name AS hotelNombre, h.ciudad AS hotelCiudad, COUNT(hab) AS totalHabitaciones FROM Hoteles h LEFT JOIN Habitaciones hab ON h.id = hab.hotel.id WHERE h.activo = true GROUP BY h.id, h.name, h.ciudad")
    List<Object[]> findHotelesConConteoHabitaciones();

    List<Hoteles> findByActivo(Boolean activo);
}

