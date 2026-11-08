package com.proyecto_ing_software.proyecto.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.proyecto_ing_software.proyecto.models.TarifaTemporada;

@Repository
public interface TarifaTemporadaRepository extends JpaRepository<TarifaTemporada, Long> {

    // Consulta original (puedes dejarla si la usas en otro lado)
    @Query("SELECT t.precioNoche FROM TarifaTemporada t WHERE t.tipoHabitacion.id_tipo = :idTipo AND :fecha BETWEEN t.fechaInicio AND t.fechaFin")
    Double findPrecioPorFechaYTipo(@Param("fecha") LocalDate fecha, @Param("idTipo") Integer idTipo);

    // NUEVA CONSULTA OPTIMIZADA (Trae todas las reglas que crucen con las fechas
    // del cliente)
    @Query("SELECT t FROM TarifaTemporada t WHERE t.tipoHabitacion.id_tipo = :idTipo AND t.fechaInicio <= :fechaSalida AND t.fechaFin >= :fechaLlegada")
    List<TarifaTemporada> findTemporadasPorRangoYTipo(@Param("fechaLlegada") LocalDate fechaLlegada,
            @Param("fechaSalida") LocalDate fechaSalida, @Param("idTipo") Integer idTipo);
}