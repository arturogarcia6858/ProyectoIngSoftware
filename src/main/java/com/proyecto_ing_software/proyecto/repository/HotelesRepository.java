package com.proyecto_ing_software.proyecto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.Hoteles;

@Repository
public interface HotelesRepository extends JpaRepository<Hoteles, Integer>{
    @Query("SELECT h.name AS hotelNombre, h.ciudad AS hotelCiudad, COUNT(hab) AS totalHabitaciones FROM Hoteles h LEFT JOIN Habitaciones hab ON h.id = hab.hotel.id WHERE h.activo = true GROUP BY h.id, h.name, h.ciudad")
    List<Object[]> findHotelesConConteoHabitaciones();

    List<Hoteles> findByActivo(Boolean activo);

    boolean existsByTelefono(String telefono);

    boolean existsByName(String nombre);
    boolean existsByEmail(String email);

    Hoteles findByName(String nombre);

    // Validaciones para EDICIÓN (buscan si otro ID diferente ya tiene ese valor)
    @Query("SELECT COUNT(h) > 0 FROM Hoteles h WHERE h.telefono = :telefono AND h.id != :id")
    boolean existsByTelefonoAndIdNot(@Param("telefono") String telefono, @Param("id") Integer id);

    @Query("SELECT COUNT(h) > 0 FROM Hoteles h WHERE h.name = :name AND h.id != :id")
    boolean existsByNombreAndIdNot(@Param("name") String nombre, @Param("id") Integer id);

    @Query("SELECT COUNT(h) > 0 FROM Hoteles h WHERE h.email = :email AND h.id != :id")
    boolean existsByEmailAndIdNot(@Param("email") String email, @Param("id") Integer id);
}

